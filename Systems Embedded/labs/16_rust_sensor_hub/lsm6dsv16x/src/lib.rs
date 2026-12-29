//! Minimal LSM6DSV16X IMU driver. It knows registers, not chips or pins.
#![no_std]

use embedded_hal_async::i2c::I2c;

const WHO_AM_I: u8 = 0x0F;
const CHIP_ID: u8 = 0x70;
const OUTX_L_G: u8 = 0x22; // gyro x, y, z then accel x, y, z, low byte first

/// One measurement in raw sensor counts.
#[derive(Clone, Copy, Debug, Default, PartialEq)]
#[cfg_attr(feature = "defmt", derive(defmt::Format))]
pub struct Sample {
    pub gyro: [i16; 3],
    pub accel: [i16; 3],
}

impl Sample {
    fn decode(raw: &[u8; 12]) -> Self {
        let word = |i: usize| i16::from_le_bytes([raw[2 * i], raw[2 * i + 1]]);
        Self {
            gyro: [word(0), word(1), word(2)],
            accel: [word(3), word(4), word(5)],
        }
    }

    /// Acceleration in thousandths of g. One count is 0.061 mg in the +/-2 g range.
    pub fn accel_mg(&self) -> [i32; 3] {
        self.accel.map(|counts| i32::from(counts) * 61 / 1000)
    }
}

#[derive(Debug, PartialEq)]
#[cfg_attr(feature = "defmt", derive(defmt::Format))]
pub enum Error<E> {
    /// The bus failed: loose wire, wrong address or no power.
    Bus(E),
    /// Something answered, but WHO_AM_I was not 0x70.
    WrongChip(u8),
}

pub struct Lsm6dsv16x<I> {
    i2c: I,
    addr: u8,
}

impl<I: I2c> Lsm6dsv16x<I> {
    pub fn new(i2c: I) -> Self {
        Self { i2c, addr: 0x6A }
    }

    /// Finds the chip at 0x6A or 0x6B and starts 120 Hz sampling with data-ready on INT1.
    pub async fn init(&mut self) -> Result<(), Error<I::Error>> {
        let mut id = [0];
        self.addr = 0x6A;
        if self.read_regs(WHO_AM_I, &mut id).await.is_err() {
            self.addr = 0x6B; // the board ties SA0 high
            self.read_regs(WHO_AM_I, &mut id).await?;
        }
        if id[0] != CHIP_ID {
            return Err(Error::WrongChip(id[0]));
        }
        self.write_reg(0x12, 0x44).await?; // CTRL3: no half-updated values, auto-increment
        self.write_reg(0x0D, 0x01).await?; // INT1_CTRL: accel data ready
        self.write_reg(0x10, 0x06).await?; // CTRL1: accel 120 Hz
        self.write_reg(0x11, 0x06).await // CTRL2: gyro 120 Hz
    }

    /// Reads one sample. This also lets INT1 go low again.
    pub async fn read(&mut self) -> Result<Sample, Error<I::Error>> {
        let mut raw = [0; 12];
        self.read_regs(OUTX_L_G, &mut raw).await?;
        Ok(Sample::decode(&raw))
    }

    async fn read_regs(&mut self, reg: u8, buf: &mut [u8]) -> Result<(), Error<I::Error>> {
        self.i2c
            .write_read(self.addr, &[reg], buf)
            .await
            .map_err(Error::Bus)
    }

    async fn write_reg(&mut self, reg: u8, value: u8) -> Result<(), Error<I::Error>> {
        self.i2c
            .write(self.addr, &[reg, value])
            .await
            .map_err(Error::Bus)
    }
}
