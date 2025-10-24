/**
 * synchronized 키워드 - 동시성 문제 해결
 *
 * [개념]
 * synchronized: 메서드나 블록에 대한 상호 배제(Mutual Exclusion) 보장
 * - 한 번에 하나의 쓰레드만 synchronized 영역에 진입 가능
 * - 자바의 모든 객체는 내부적으로 lock(monitor)을 가짐
 *
 * [동작 원리]
 * 1. 쓰레드가 synchronized 메서드 호출 시도
 * 2. 해당 객체(static 메서드의 경우 Class 객체)의 lock 획득 시도
 * 3. lock을 획득한 쓰레드만 메서드 실행
 * 4. 다른 쓰레드들은 lock이 해제될 때까지 대기(blocking)
 * 5. 메서드 종료 시 자동으로 lock 해제
 *
 * [왜 동시성 문제가 해결되는가?]
 * - 원자성(Atomicity): count++ 연산 전체가 하나의 단위로 실행됨
 * - 가시성(Visibility): lock 해제 시 변경사항이 메인 메모리에 flush됨
 * - 순서성(Ordering): happens-before 관계 보장
 *
 * [단점]
 * - 성능: lock 대기로 인한 오버헤드
 * - 블로킹: 대기 중인 쓰레드는 CPU를 사용하지 못함
 */
public class Solution1_Synchronized {

    static int count = 0;

    public Solution1_Synchronized() {

    }
    // static 메서드의 synchronized: Solution1_Synchronized.class 객체의 lock 사용
    static synchronized void increment() {
        count++;  // 이 연산 전체가 원자적으로 실행됨
    }

    public static void main(String[] args) throws InterruptedException {
        Thread[] threads = new Thread[10];

        for (int t = 0; t <10 ; t++) {
            threads[t] = new Thread(() -> {
                for (int i = 0; i <10000 ; i++) {
                    increment();
                }
            });
        }

        for (Thread t : threads) {
            t.start();
        }
        for (Thread t : threads) {
            t.join();
        }
        System.out.println("[Synchronized] 최종 count: " + count);
        System.out.println("예상값: 100000");

    }
}
