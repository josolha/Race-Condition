import java.util.concurrent.atomic.AtomicInteger;

/**
 * AtomicInteger - Lock-Free 방식의 동시성 해결
 *
 * [개념]
 * AtomicInteger: 원자적 연산을 제공하는 정수 래퍼 클래스
 * - java.util.concurrent.atomic 패키지
 * - Lock을 사용하지 않는 Non-blocking 알고리즘
 *
 * [동작 원리: CAS (Compare-And-Swap)]
 * incrementAndGet() 내부 동작:
 * 1. 현재 값 읽기 (expected = 100)
 * 2. 새로운 값 계산 (newValue = 101)
 * 3. CAS 연산: "만약 현재 값이 여전히 100이면 101로 변경"
 *    - 성공: 값 변경 완료, 반환
 *    - 실패: 다른 쓰레드가 값을 변경함 → 1단계부터 재시도 (spin)
 *
 * CAS는 CPU의 하드웨어 명령어 (예: x86의 CMPXCHG)로 구현되어
 * 원자성이 하드웨어 레벨에서 보장됨!
 *
 * [왜 동시성 문제가 해결되는가?]
 * - CAS 연산 자체가 원자적 (CPU 명령어 레벨)
 * - 실패 시 자동으로 재시도하여 결국 성공
 * - volatile 변수 사용으로 가시성 보장
 *
 * [synchronized/Lock vs Atomic]
 * Atomic의 장점:
 * - Lock-Free: 쓰레드가 블로킹되지 않음 (대기 시간 없음)
 * - 성능: lock 획득/해제 오버헤드가 없음
 * - 단순 연산(증감, 덧셈)에 최적화
 *
 * Atomic의 단점:
 * - 경쟁이 심하면 재시도(spin)가 많아져 오히려 느릴 수 있음
 * - 복잡한 복합 연산에는 부적합
 *
 * [언제 사용하는가?]
 * - 카운터, 시퀀스 번호 생성 등 단순 연산
 * - 높은 성능이 필요한 경우
 * - 복합 연산이 필요 없는 경우
 */
public class Solution3_Atomic {
    static AtomicInteger count = new AtomicInteger(0);  // 원자적 정수

    public Solution3_Atomic() {
    }

    public static void main(String[] args) throws InterruptedException {
        Thread[] threads = new Thread[10];

        for(int i = 0; i < 10; ++i) {
            threads[i] = new Thread(() -> {
                for(int j = 0; j < 10000; ++j) {
                    count.incrementAndGet();  // 원자적 증가: CAS 알고리즘으로 구현
                    // 내부적으로: do { 현재값 읽기, +1 계산, CAS 시도 } while(실패);
                }

            });
        }

        for(Thread t : threads) {
            t.start();
        }

        for(Thread t : threads) {
            t.join();
        }

        System.out.println("[AtomicInteger] 최종 count: " + count.get());
        System.out.println("예상값: 100000");
    }
}