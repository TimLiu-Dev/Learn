//! Runs on your Mac. The mock fails a test if the bus traffic differs in any byte.
use embassy_futures::block_on;
use embedded_hal_async::i2c::{ErrorKind, NoAcknowledgeSource};
use embedded_hal_mock::eh1::i2c::{Mock, Transaction};
use lsm6dsv16x::{Error, Lsm6dsv16x, Sample};

const NACK: ErrorKind = ErrorKind::NoAcknowledge(NoAcknowledgeSource::Address);

fn setup_writes(addr: u8) -> [Transaction; 4] {
    [[0x12, 0x44], [0x0D, 0x01], [0x10, 0x06], [0x11, 0x06]]
        .map(|bytes| Transaction::write(addr, bytes.to_vec()))
}

#[test]
fn init_checks_the_id_then_configures() {
    let mut expected = vec![Transaction::write_read(0x6A, vec![0x0F], vec![0x70])];
    expected.extend(setup_writes(0x6A));
    let mut bus = Mock::new(&expected);

    let mut imu = Lsm6dsv16x::new(bus.clone());
    assert_eq!(block_on(imu.init()), Ok(()));
    bus.done(); // every expected transfer must have happened
}

#[test]
fn init_falls_back_to_the_second_address() {
    let mut expected = vec![
        Transaction::write_read(0x6A, vec![0x0F], vec![0x00]).with_error(NACK),
        Transaction::write_read(0x6B, vec![0x0F], vec![0x70]),
    ];
    expected.extend(setup_writes(0x6B));
    let mut bus = Mock::new(&expected);

    let mut imu = Lsm6dsv16x::new(bus.clone());
    assert_eq!(block_on(imu.init()), Ok(()));
    bus.done();
}

#[test]
fn init_rejects_a_different_chip() {
    let mut bus = Mock::new(&[Transaction::write_read(0x6A, vec![0x0F], vec![0x6C])]);
    let mut imu = Lsm6dsv16x::new(bus.clone());
    assert_eq!(block_on(imu.init()), Err(Error::WrongChip(0x6C)));
    bus.done();
}

#[test]
fn read_decodes_signed_little_endian() {
    let raw = vec![1, 0, 0xFF, 0xFF, 0, 1, 0, 0, 0x00, 0x80, 0x09, 0x40];
    let mut bus = Mock::new(&[Transaction::write_read(0x6A, vec![0x22], raw)]);
    let mut imu = Lsm6dsv16x::new(bus.clone());

    let sample = block_on(imu.read()).unwrap();
    let expected = Sample {
        gyro: [1, -1, 256],
        accel: [0, -32768, 16393],
    };
    assert_eq!(sample, expected);
    assert_eq!(sample.accel_mg(), [0, -1998, 999]);
    bus.done();
}

#[test]
fn read_reports_a_bus_error() {
    let mut bus =
        Mock::new(&[Transaction::write_read(0x6A, vec![0x22], vec![0; 12]).with_error(NACK)]);
    let mut imu = Lsm6dsv16x::new(bus.clone());
    assert_eq!(block_on(imu.read()), Err(Error::Bus(NACK)));
    bus.done();
}
