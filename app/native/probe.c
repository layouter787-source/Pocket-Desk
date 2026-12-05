/*
 * Teste de execução da Fase 0 (PocketDesk).
 * Programa nativo mínimo: só lê informações do sistema e testa operações de memória
 * que um tradutor de CPU (como o Box64) normalmente precisa.
 *
 * Com o argumento "syscalls", faz um levantamento de quais chamadas de sistema o filtro
 * de segurança (seccomp) do Android permite. Cada chamada roda em um processo filho com
 * argumentos zerados (retorna erro sem efeito colateral); se o filtro bloquear, só o filho morre.
 *
 * Não faz rede, não grava arquivos e não acessa dados do usuário.
 */
#include <errno.h>
#include <signal.h>
#include <stdio.h>
#include <string.h>
#include <sys/mman.h>
#include <sys/syscall.h>
#include <sys/utsname.h>
#include <sys/wait.h>
#include <unistd.h>

struct sc {
    const char *name;
    long nr;
};

/* Números de chamadas de sistema do arm64 (tabela genérica do Linux). */
static const struct sc kSyscalls[] = {
    {"set_tid_address", 96},
    {"set_robust_list", 99},
    {"sched_getaffinity", 123},
    {"prlimit64", 261},
    {"getrandom", 278},
    {"membarrier", 283},
    {"statx", 291},
    {"rseq", 293},
    {"pidfd_open", 434},
    {"clone3", 435},
    {"close_range", 436},
    {"openat2", 437},
    {"faccessat2", 439},
    {"epoll_pwait2", 441},
    {"futex_waitv", 449},
    {"fchmodat2", 452},
    {"mseal", 462},
};

static int survey(void) {
    printf("Chamadas de sistema testadas em processos filhos (arm64):\n");
    for (size_t i = 0; i < sizeof(kSyscalls) / sizeof(kSyscalls[0]); i++) {
        fflush(stdout);
        pid_t pid = fork();
        if (pid < 0) {
            printf("%s (%ld): fork falhou (%s)\n", kSyscalls[i].name, kSyscalls[i].nr, strerror(errno));
            continue;
        }
        if (pid == 0) {
            syscall(kSyscalls[i].nr, 0L, 0L, 0L, 0L, 0L, 0L);
            _exit(0);
        }
        int status = 0;
        waitpid(pid, &status, 0);
        if (WIFSIGNALED(status)) {
            if (WTERMSIG(status) == SIGSYS) {
                printf("%s (%ld): BLOQUEADA (SIGSYS)\n", kSyscalls[i].name, kSyscalls[i].nr);
            } else {
                printf("%s (%ld): filho encerrou pelo sinal %d\n",
                       kSyscalls[i].name, kSyscalls[i].nr, WTERMSIG(status));
            }
        } else {
            printf("%s (%ld): permitida\n", kSyscalls[i].name, kSyscalls[i].nr);
        }
    }
    fflush(stdout);
    return 0;
}

int main(int argc, char **argv) {
    if (argc > 1 && strcmp(argv[1], "syscalls") == 0) {
        return survey();
    }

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
