import java.util.concurrent.locks.ReentrantLock;

/**
 * ReentrantLock - 명시적 락을 사용한 동시성 해결
 *
 * [개념]
 * ReentrantLock: java.util.concurrent.locks 패키지의 명시적 락
 * - synchronized보다 더 유연한 락 메커니즘
 * - "Reentrant"(재진입): 같은 쓰레드가 이미 획득한 락을 다시 획득 가능
 *
 * [동작 원리]
 * 1. lock.lock(): 락 획득 시도 (획득할 때까지 대기)
 * 2. 임계 영역(critical section) 실행
 * 3. lock.unlock(): 락 해제 (반드시 finally 블록에서!)
 *
 * [왜 동시성 문제가 해결되는가?]
 * - synchronized와 동일한 상호 배제(Mutual Exclusion) 제공
 * - 한 번에 하나의 쓰레드만 lock.lock()과 lock.unlock() 사이 코드 실행
 * - 원자성, 가시성, 순서성 모두 보장
 *
 * [synchronized vs ReentrantLock]
 * ReentrantLock의 장점:
 * - tryLock(): 락 획득 시도, 실패 시 대기하지 않고 false 반환
 * - tryLock(timeout): 일정 시간만 대기
 * - lockInterruptibly(): 인터럽트 가능한 락 획득
 * - 공정성(fairness) 정책 설정 가능: new ReentrantLock(true)
 * - 락 획득/해제를 다른 메서드에서 할 수 있음
 *
 * [주의사항]
 * - 반드시 unlock()을 호출해야 함 (안 그러면 데드락!)
 * - try-finally 패턴 필수
 */
public class Solution2_ReentrantLock {
    static int count = 0;
    static ReentrantLock lock = new ReentrantLock();  // 명시적 락 객체 생성

    public Solution2_ReentrantLock() {
    }

    static void increment() {
        lock.lock();  // 락 획득 (다른 쓰레드는 여기서 대기)

        try {
            ++count;  // 임계 영역: 한 번에 하나의 쓰레드만 실행
        } finally {
            lock.unlock();  // 반드시 락 해제! (예외 발생해도 실행되도록 finally)
        }

    }

    public static void main(String[] args) throws InterruptedException {
        Thread[] threads = new Thread[10];

        for(int i = 0; i < 10; ++i) {
            threads[i] = new Thread(() -> {
                for(int j = 0; j < 10000; ++j) {
                    increment();
                }

            });
        }

        for(Thread t : threads) {
            t.start();
        }

        for(Thread t : threads) {
            t.join();
        }

        System.out.println("[ReentrantLock] 최종 count: " + count);
        System.out.println("예상값: 100000");
    }
}