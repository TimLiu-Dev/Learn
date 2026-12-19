#include <stddef.h>

enum { FIRST_FIT, BEST_FIT };

void   mm_init(int policy);      /* empties the arena and picks the search policy */
void  *mm_malloc(size_t n);      /* NULL if n == 0 or nothing fits */
void   mm_free(void *p);         /* p must come from mm_malloc; NULL does nothing */
int    mm_check(void);           /* walks every block; returns the number of broken rules */
void   mm_dump(void);            /* prints the heap as [A size][F size]... */
int    mm_in_use(void);          /* how many blocks are allocated right now */
size_t mm_high_water(void);      /* highest byte ever handed out, from the heap start */
