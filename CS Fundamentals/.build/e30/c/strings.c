#include <stdio.h>
#include <string.h>

struct point  { int x; int y; };
struct person { char name[8]; int age; struct point home; };
struct padded { char c; int i; };

int main(void) {
    char s[] = "cat";                                 /* 'c' 'a' 't' '\0' */
    printf("strlen %zu, sizeof %zu, s[3] == 0: %d\n", strlen(s), sizeof s, s[3] == '\0');
    printf("strlen(\"naïve\") = %zu bytes\n", strlen("naïve"));

    struct person ada = {"Ada", 36, {1, 2}};
    struct person copy = ada;                         /* copies all 20 bytes */
    copy.age = 37;
    struct person *ptr = &ada;                        /* an alias, like a Java reference */
    ptr->age = 99;
    printf("ada.age %d, copy.age %d, sizeof(struct person) %zu\n", ada.age, copy.age, sizeof(struct person));
    printf("sizeof(struct padded) %zu, not 5\n", sizeof(struct padded));
    return 0;
}
