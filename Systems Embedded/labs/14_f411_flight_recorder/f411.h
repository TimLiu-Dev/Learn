/* Only the STM32F411 registers this lab uses, copied from RM0383. Base addresses: section 2.3. */
#ifndef F411_H
#define F411_H
#include <stdint.h>

typedef volatile uint32_t reg32;

typedef struct { reg32 MODER, OTYPER, OSPEEDR, PUPDR, IDR, ODR, BSRR, LCKR, AFR[2]; } GPIO_t;
typedef struct { reg32 SR, DR, BRR, CR1, CR2, CR3, GTPR; } USART_t;
typedef struct { reg32 CR1, CR2, SR, DR, CRCPR, RXCRCR, TXCRCR, I2SCFGR, I2SPR; } SPI_t;
typedef struct { reg32 CR1, CR2, OAR1, OAR2, DR, SR1, SR2, CCR, TRISE, FLTR; } I2C_t;
typedef struct { reg32 CR, NDTR, PAR, M0AR, M1AR, FCR; } DMA_Stream_t;
typedef struct { reg32 LISR, HISR, LIFCR, HIFCR; DMA_Stream_t S[8]; } DMA_t;
typedef struct { reg32 IMR, EMR, RTSR, FTSR, SWIER, PR; } EXTI_t;
typedef struct { reg32 MEMRMP, PMC, EXTICR[4], CMPCR; } SYSCFG_t;
typedef struct { reg32 CTRL, LOAD, VAL, CALIB; } SysTick_t;

#define GPIOA    ((GPIO_t *)0x40020000U)
#define GPIOB    ((GPIO_t *)0x40020400U)
#define GPIOC    ((GPIO_t *)0x40020800U)
#define USART1   ((USART_t *)0x40011000U)
#define SPI1     ((SPI_t *)0x40013000U)
#define I2C1     ((I2C_t *)0x40005400U)
#define DMA2     ((DMA_t *)0x40026400U)
#define EXTI     ((EXTI_t *)0x40013C00U)
#define SYSCFG   ((SYSCFG_t *)0x40013800U)
#define SYSTICK  ((SysTick_t *)0xE000E010U)

#define RCC_AHB1ENR (*(reg32 *)0x40023830U)
#define RCC_APB1ENR (*(reg32 *)0x40023840U)
#define RCC_APB2ENR (*(reg32 *)0x40023844U)
#define NVIC_ISER   ((reg32 *)0xE000E100U)
#define SCB_SHPR3   (*(reg32 *)0xE000ED20U)
#define SCB_ICSR    (*(reg32 *)0xE000ED04U)

#define IRQ_EXTI1        7U
#define IRQ_DMA2_STREAM3 59U

/* PendSV is an interrupt that software starts. It is used here at the lowest priority. */
static inline void pendsv_lowest_priority(void) { SCB_SHPR3 |= 0xFFU << 16; }
static inline void pendsv_request(void) { SCB_ICSR = 1U << 28; }

static inline void nvic_enable(uint32_t irq) { NVIC_ISER[irq / 32U] = 1U << (irq % 32U); }
#endif
