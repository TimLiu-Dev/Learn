//! IMU task -> Channel -> display task, plus a heartbeat in main.
#![no_std]
#![no_main]

use core::sync::atomic::{AtomicU32, Ordering};

use defmt::{info, warn};
use embassy_executor::Spawner;
use embassy_futures::select::{Either, select};
use embassy_stm32::exti::{self, ExtiInput};
use embassy_stm32::gpio::{Level, Output, Pull, Speed};
use embassy_stm32::i2c::{self, I2c};
use embassy_stm32::mode::Async;
use embassy_stm32::spi::{self, Spi};
use embassy_stm32::time::Hertz;
use embassy_stm32::{Peri, bind_interrupts, dma, interrupt, peripherals};
use embassy_sync::blocking_mutex::raw::CriticalSectionRawMutex;
use embassy_sync::channel::Channel;
use embassy_sync::signal::Signal;
use embassy_time::{Delay, Duration, Ticker, Timer, with_timeout};
use embedded_graphics::pixelcolor::BinaryColor;
use embedded_graphics::prelude::*;
use embedded_graphics::primitives::{Line, PrimitiveStyle};
use embedded_hal_bus::spi::{ExclusiveDevice, NoDelay};
use lsm6dsv16x::{Lsm6dsv16x, Sample};
use ssd1306::mode::BufferedGraphicsModeAsync;
use ssd1306::{Ssd1306Async, prelude::*};
use {defmt_rtt as _, panic_probe as _};

bind_interrupts!(struct Irqs {
    EXTI1 => exti::InterruptHandler<interrupt::typelevel::EXTI1>;
    I2C1_EV => i2c::EventInterruptHandler<peripherals::I2C1>;
    I2C1_ER => i2c::ErrorInterruptHandler<peripherals::I2C1>;
    DMA1_STREAM0 => dma::InterruptHandler<peripherals::DMA1_CH0>; // I2C1 receive
    DMA1_STREAM6 => dma::InterruptHandler<peripherals::DMA1_CH6>; // I2C1 transmit
    DMA2_STREAM3 => dma::InterruptHandler<peripherals::DMA2_CH3>; // SPI1 transmit
});

struct ImuBus {
    i2c: Peri<'static, peripherals::I2C1>,
    scl: Peri<'static, peripherals::PB8>,
    sda: Peri<'static, peripherals::PB9>,
    tx: Peri<'static, peripherals::DMA1_CH6>,
    rx: Peri<'static, peripherals::DMA1_CH0>,
}
type OledSpi = ExclusiveDevice<Spi<'static, Async, spi::mode::Master>, Output<'static>, NoDelay>;
type Oled = Ssd1306Async<
    SPIInterface<OledSpi, Output<'static>>,
    DisplaySize128x64,
    BufferedGraphicsModeAsync<DisplaySize128x64>,
>;

static SAMPLES: Channel<CriticalSectionRawMutex, Sample, 64> = Channel::new(); // every sample counts
static IMU_OK: Signal<CriticalSectionRawMutex, bool> = Signal::new(); // only the newest state counts
static DROPPED: AtomicU32 = AtomicU32::new(0);

#[embassy_executor::task]
async fn imu_task(mut bus: ImuBus, mut int1: ExtiInput<'static, Async>) {
    loop {
        // A new I2c resets the I2C hardware. After a loose wire it can stay "busy" for ever.
        let mut config = i2c::Config::default();
        config.frequency = Hertz::khz(400);
        config.sda_pullup = true; // a pulled-out wire reads high, so we get a clean Nack
        config.scl_pullup = true;
        let mut imu = Lsm6dsv16x::new(I2c::new(
            bus.i2c.reborrow(), bus.scl.reborrow(), bus.sda.reborrow(),
            bus.tx.reborrow(), bus.rx.reborrow(), Irqs, config,
        ));
        match with_timeout(Duration::from_millis(100), imu.init()).await {
            Ok(Ok(())) => IMU_OK.signal(true),
            Ok(Err(e)) => warn!("IMU: {}", e),
            Err(_) => warn!("IMU: the bus is stuck"),
        }
        // Leaves the loop on the first problem, so the IMU is set up again
        while let Ok(Ok(sample)) = with_timeout(Duration::from_millis(100), async {
            int1.wait_for_high().await; // INT1 stays high until the sample is read
            imu.read().await
        })
        .await
        {
            if SAMPLES.try_send(sample).is_err() {
                DROPPED.fetch_add(1, Ordering::Relaxed); // full: count it, never wait
            }
        }
        IMU_OK.signal(false);
        Timer::after_secs(1).await;
    }
}

#[embassy_executor::task]
async fn display_task(mut oled: Oled, mut rst: Output<'static>) {
    let _ = oled.reset(&mut rst, &mut Delay).await;
    if oled.init().await.is_err() {
        warn!("OLED: init failed");
    }
    let mut x = 0;
    loop {
        let mut next = Some(SAMPLES.receive().await); // sleeps until there is data
        while let Some(sample) = next {
            plot(&mut oled, x, &sample);
            x = (x + 1) % 128;
            next = SAMPLES.try_receive().ok(); // draw all that is waiting, then flush once
        }
        if oled.flush().await.is_err() {
            warn!("OLED: flush failed");
        }
    }
}

/// Clears one column and draws the vertical acceleration in it. +/-2 g spans 64 rows.
fn plot(oled: &mut Oled, x: i32, sample: &Sample) {
    let column = Line::new(Point::new(x, 0), Point::new(x, 63));
    let _ = column
        .into_styled(PrimitiveStyle::with_stroke(BinaryColor::Off, 1))
        .draw(oled);
    let row = (32 - i32::from(sample.accel[2]) / 1024).clamp(0, 63);
    oled.set_pixel(x as u32, row as u32, true);
}

#[embassy_executor::main]
async fn main(spawner: Spawner) {
    let p = embassy_stm32::init(Default::default()); // 16 MHz internal clock
    info!("boot ok");

    let _flash_cs = Output::new(p.PA4, Level::High, Speed::Low); // keeps the onboard flash quiet
    let mut led = Output::new(p.PC13, Level::High, Speed::Low); // high = off

    let bus = ImuBus { i2c: p.I2C1, scl: p.PB8, sda: p.PB9, tx: p.DMA1_CH6, rx: p.DMA1_CH0 };
    let int1 = ExtiInput::new(p.PB1, p.EXTI1, Pull::Down, Irqs);

    let mut spi_config = spi::Config::default();
    spi_config.frequency = Hertz::mhz(8);
    let spi = Spi::new_txonly(p.SPI1, p.PA5, p.PA7, p.DMA2_CH3, Irqs, spi_config);
    let cs = Output::new(p.PB0, Level::High, Speed::High);
    let dc = Output::new(p.PB10, Level::Low, Speed::High);
    let rst = Output::new(p.PB12, Level::High, Speed::Low);
    let spi_device = defmt::unwrap!(ExclusiveDevice::new_no_delay(spi, cs));
    let oled = Ssd1306Async::new(
        SPIInterface::new(spi_device, dc),
        DisplaySize128x64,
        DisplayRotation::Rotate0,
    )
    .into_buffered_graphics_mode();

    spawner.spawn(defmt::unwrap!(imu_task(bus, int1)));
    spawner.spawn(defmt::unwrap!(display_task(oled, rst)));

    // Heartbeat: slow while the IMU works, fast while it is missing
    let mut beat = Ticker::every(Duration::from_millis(500));
    loop {
        match select(beat.next(), IMU_OK.wait()).await {
            Either::First(()) => {
                led.toggle();
                info!(
                    "waiting={} dropped={}",
                    SAMPLES.len(),
                    DROPPED.load(Ordering::Relaxed)
                );
            }
            Either::Second(ok) => {
                info!("imu ok: {}", ok);
                beat = Ticker::every(Duration::from_millis(if ok { 500 } else { 100 }));
            }
        }
    }
}
