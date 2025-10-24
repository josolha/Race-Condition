/**
 * volatile 키워드 - Race Condition을 해결하지 못하는 예제
 *
 * [개념]
 * volatile: 변수의 가시성(Visibility)을 보장하는 키워드
 * - 모든 쓰레드가 변수의 최신 값을 메인 메모리에서 직접 읽음
 * - CPU 캐시가 아닌 메인 메모리에 직접 read/write
 *
 * [왜 Race Condition이 해결되지 않는가?]
 * count++ 연산은 3단계로 이루어짐:
 *   1. 메모리에서 count 값 읽기 (read)
 *   2. 값을 1 증가 (add)
 *   3. 증가된 값을 메모리에 쓰기 (write)
 *
 * volatile은 각 단계(read, write)의 가시성만 보장할 뿐,
 * 3단계 전체의 원자성(Atomicity)을 보장하지 않음!
 *
 * 예시:
 *   Thread1: count 읽음 (100) → +1 계산 중
 *   Thread2: count 읽음 (100) → +1 계산 → count에 101 저장
 *   Thread1: +1 계산 완료 → count에 101 저장 (Thread2의 증가분 손실!)
 *
 * [언제 사용하는가?]
 * - boolean flag 같은 단순 상태 변수 (read/write가 원자적)
 * - 복합 연산(++, --, +=)이 아닌 단순 할당(=)만 할 때
 *
 * 예: volatile boolean running = true;
 *     Thread1: while(running) { ... }
 *     Thread2: running = false;  // 즉시 Thread1에 반영됨
 */
public class Solution_Volatile {

    static volatile int count = 0;  // 가시성만 보장, 원자성은 보장 안됨!

    public Solution_Volatile() {

    }

    public static void main(String[] args) throws InterruptedException {
        Thread[] threads = new Thread[10];

        for (int t = 0; t <10 ; t++) {
            threads[t] = new Thread(() -> {
                for (int i = 0; i <10000 ; i++) {
                    count++;  // 문제: 3단계 연산이 원자적이지 않음!
                    // 실제로는: temp = count; temp = temp + 1; count = temp;
                }
            });
        }

        for (Thread t : threads) {
            t.start();
        }
        for (Thread t : threads) {
            t.join();
        }
        System.out.println("[Volatile - 해결 안됨!] 최종 count: " + count);
        System.out.println("예상값: 100000");
        System.out.println("\n설명: volatile은 가시성만 보장하고, count++의 원자성은 보장하지 않습니다!");
        System.out.println("따라서 여러 쓰레드가 동시에 count를 증가시킬 때 일부 증가분이 손실됩니다.");
    }
}
