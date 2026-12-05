/*
 * Teste de execução da Fase 0 (PocketDesk).
 * Programa nativo mínimo: só lê informações do sistema e testa duas operações
 * de memória que um tradutor de CPU (como o Box64) normalmente precisa.
 * Não faz rede, não grava arquivos e não acessa dados do usuário.
 */
#include <errno.h>
#include <stdio.h>
#include <string.h>
#include <sys/mman.h>
#include <sys/utsname.h>
#include <unistd.h>

int main(void) {
    struct utsname u;
    if (uname(&u) == 0) {
        printf("uname.machine=%s\n", u.machine);
        printf("uname.release=%s\n", u.release);
    }
    printf("pid=%d\n", (int)getpid());

    long page = sysconf(_SC_PAGESIZE);
    printf("page_size=%ld\n", page);
    size_t len = (size_t)page;

    /* Memória anônima leitura+escrita+execução de uma vez */
    void *p = mmap(NULL, len, PROT_READ | PROT_WRITE | PROT_EXEC,
                   MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    if (p == MAP_FAILED) {
        printf("mmap_rwx=falhou (%s)\n", strerror(errno));
    } else {
        printf("mmap_rwx=ok\n");
        munmap(p, len);
    }

    /* Escrever e depois trocar para executável (padrão de compilador JIT) */
    p = mmap(NULL, len, PROT_READ | PROT_WRITE,
             MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    if (p == MAP_FAILED) {
        printf("mmap_rw=falhou (%s)\n", strerror(errno));
    } else {
        if (mprotect(p, len, PROT_READ | PROT_EXEC) == 0) {
            printf("mprotect_rw_para_rx=ok\n");
        } else {
            printf("mprotect_rw_para_rx=falhou (%s)\n", strerror(errno));
        }
        munmap(p, len);
    }

    fflush(stdout);
    return 0;
}
