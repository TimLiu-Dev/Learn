//! Sends ten IMU readings per second by UDP over Wi-Fi.
#![no_std]
#![no_main]

use core::fmt::Write;
use core::net::Ipv4Addr;

use defmt::{info, warn};
use embassy_executor::Spawner;
use embassy_net::udp::{PacketMetadata, UdpSocket};
use embassy_net::{Runner, StackResources};
use embassy_sync::blocking_mutex::raw::CriticalSectionRawMutex;
use embassy_sync::signal::Signal;
use embassy_time::{Duration, Timer, with_timeout};
use esp_hal::Async;
use esp_hal::clock::CpuClock;
use esp_hal::gpio::{Input, InputConfig, Pull};
use esp_hal::i2c::master::{Config as I2cConfig, I2c};
use esp_hal::rng::Rng;
use esp_hal::time::Rate;
use esp_hal::timer::timg::TimerGroup;
use esp_radio::wifi::sta::StationConfig;
use esp_radio::wifi::{
    AuthenticationMethodConfig, Config as WifiConfig, ControllerConfig, Interface, WifiController,
};
use lsm6dsv16x::{Lsm6dsv16x, Sample};
use panic_rtt_target as _;
use static_cell::StaticCell;

esp_bootloader_esp_idf::esp_app_desc!();

// Read from your shell when you build, so they are never in the source. They ARE in the binary.
const WIFI_SSID: &str = env!("WIFI_SSID");
const WIFI_PASSWORD: &str = env!("WIFI_PASSWORD");
const HOST_IP: &str = env!("HOST_IP"); // your laptop
const PORT: u16 = 9000;

static LATEST: Signal<CriticalSectionRawMutex, Sample> = Signal::new(); // newest sample wins

#[embassy_executor::task]
async fn imu_task(mut imu: Lsm6dsv16x<I2c<'static, Async>>, mut int1: Input<'static>) {
    loop {
        match with_timeout(Duration::from_millis(100), imu.init()).await {
            Ok(Ok(())) => info!("imu ok"),
            Ok(Err(e)) => warn!("IMU: {}", e),
            Err(_) => warn!("IMU: the bus is stuck"),
        }
        while let Ok(Ok(sample)) = with_timeout(Duration::from_millis(100), async {
            int1.wait_for_high().await;
            imu.read().await
        })
        .await
        {
            LATEST.signal(sample);
        }
        Timer::after_secs(1).await;
    }
}

/// Owns the Wi-Fi connection. Losing the access point is normal, so it retries forever.
#[embassy_executor::task]
async fn wifi_task(mut controller: WifiController<'static>) {
    loop {
        match controller.connect_async().await {
            Ok(_) => {
                info!("wifi connected");
                let _ = controller.wait_for_disconnect_async().await;
                warn!("wifi lost");
            }
            Err(e) => warn!("wifi: {}", e),
        }
        Timer::after_secs(5).await; // do not hammer the access point
    }
}

/// Moves packets between the radio and the TCP/IP stack.
#[embassy_executor::task]
async fn net_task(mut runner: Runner<'static, Interface>) {
    runner.run().await
}

#[esp_rtos::main]
async fn main(spawner: Spawner) -> ! {
    rtt_target::rtt_init_defmt!();
    let p = esp_hal::init(esp_hal::Config::default().with_cpu_clock(CpuClock::max()));

    // The radio driver allocates its buffers here. First region: RAM the bootloader has finished with
    esp_alloc::heap_allocator!(#[esp_hal::ram(reclaimed)] size: esp_bootloader_esp_idf::RECLAIMED_MEMORY_SIZE);
    esp_alloc::heap_allocator!(size: 36 * 1024);
    esp_rtos::start(TimerGroup::new(p.TIMG0).timer0);

    let i2c_config = I2cConfig::default().with_frequency(Rate::from_khz(400));
    let i2c = I2c::new(p.I2C0, i2c_config)
        .unwrap()
        .with_sda(p.GPIO5)
        .with_scl(p.GPIO6)
        .into_async();
    let int1 = Input::new(p.GPIO7, InputConfig::default().with_pull(Pull::Down));
    spawner.spawn(imu_task(Lsm6dsv16x::new(i2c), int1).unwrap());

    let station = WifiConfig::Station(
        StationConfig::default()
            .with_ssid(WIFI_SSID.try_into().unwrap())
            .with_authentication(AuthenticationMethodConfig::Wpa2Personal(
                WIFI_PASSWORD.try_into().unwrap(),
            )),
    );
    let controller = WifiController::new(
        p.WIFI,
        ControllerConfig::default().with_initial_config(station),
    )
    .unwrap();
    spawner.spawn(wifi_task(controller).unwrap());

    static RESOURCES: StaticCell<StackResources<2>> = StaticCell::new(); // DHCP + our UDP socket
    let rng = Rng::new();
    let seed = u64::from(rng.random()) << 32 | u64::from(rng.random());
    let (stack, runner) = embassy_net::new(
        Interface::station(),
        embassy_net::Config::dhcpv4(Default::default()),
        RESOURCES.init(StackResources::new()),
        seed,
    );
    spawner.spawn(net_task(runner).unwrap());

    let host: Ipv4Addr = HOST_IP
        .parse()
        .expect("HOST_IP must look like 192.168.1.20");
    let (mut rx_meta, mut rx_buf) = ([PacketMetadata::EMPTY; 1], [0; 64]);
    let (mut tx_meta, mut tx_buf) = ([PacketMetadata::EMPTY; 4], [0; 256]);
    let mut socket = UdpSocket::new(stack, &mut rx_meta, &mut rx_buf, &mut tx_meta, &mut tx_buf);
    socket.bind(PORT).unwrap();

    let mut seq: u32 = 0;
    loop {
        stack.wait_config_up().await; // pauses here while there is no Wi-Fi or no IP address

        let mut line: heapless::String<64> = heapless::String::new();
        let _ = match LATEST.try_take() {
            Some(sample) => {
                let [x, y, z] = sample.accel_mg();
                writeln!(line, "{seq},{x},{y},{z}")
            }
            None => writeln!(line, "{seq},no-imu"),
        };
        match with_timeout(Duration::from_secs(1), socket.send_to(line.as_bytes(), (host, PORT))).await {
            Ok(Ok(())) => {}
            Ok(Err(e)) => warn!("udp: {}", e),
            Err(_) => warn!("nobody answers at {}: is HOST_IP right, and the laptop awake?", HOST_IP),
        }
        if seq % 50 == 0 {
            info!(
                "sent {} packets, heap free {} bytes",
                seq,
                esp_alloc::HEAP.free()
            );
        }
        seq = seq.wrapping_add(1);
        Timer::after_millis(100).await;
    }
}
