import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ConcurrentHashMap - 동시성 안전한 HashMap
 *
 * [개념]
 * ConcurrentHashMap: 멀티쓰레드 환경에서 안전한 Map 구현체
 * - java.util.concurrent 패키지
 * - HashMap과 달리 동시성 문제 없음
 *
 * [동작 원리: 세그먼트 락 (Segment Locking) - Java 8 이전]
 * - Map을 여러 세그먼트로 분할
 * - 각 세그먼트마다 독립적인 락 사용
 * - 서로 다른 세그먼트는 동시 접근 가능 → 병렬성 향상
 *
 * [동작 원리: CAS + synchronized (Java 8 이후)]
 * - 각 버킷(bucket)마다 독립적으로 동기화
 * - 버킷이 비어있으면: CAS로 빠르게 삽입 (lock-free)
 * - 버킷에 데이터 있으면: 해당 버킷만 synchronized
 * - 결과: 더 세밀한 락(fine-grained locking)으로 높은 병렬성
 *
 * [merge() 메서드]
 * map.merge(key, value, remappingFunction):
 * - key가 없으면: value를 저장
 * - key가 있으면: remappingFunction으로 기존값과 새값을 병합
 * - 전체 연산이 원자적(atomic)으로 실행됨!
 *
 * 예시: map.merge("count", 1, Integer::sum)
 * - "count" 키가 없으면: 1 저장
 * - "count" 키가 있으면: 기존값 + 1 (Integer::sum)
 * - 읽기-수정-쓰기가 원자적으로 실행됨
 *
 * [왜 동시성 문제가 해결되는가?]
 * - merge() 메서드가 내부적으로 동기화됨
 * - 같은 키에 대한 동시 접근이 직렬화(serialized)됨
 * - 원자성, 가시성, 순서성 모두 보장
 *
 * [HashMap vs ConcurrentHashMap]
 * HashMap:
 * - 동기화 없음 → 멀티쓰레드 환경에서 Race Condition 발생
 * - 단일 쓰레드에서는 더 빠름
 *
 * ConcurrentHashMap:
 * - 동기화 제공 → 멀티쓰레드 안전
 * - 세밀한 락으로 높은 병렬성
 * - 전체 맵을 잠그지 않음 (Hashtable과의 차이)
 *
 * [언제 사용하는가?]
 * - 멀티쓰레드에서 공유되는 Map이 필요할 때
 * - 높은 읽기/쓰기 동시성이 필요할 때
 * - 락 경쟁을 줄이고 싶을 때
 */
public class Solution4_ConcurrentHashMap {
    public Solution4_ConcurrentHashMap() {
    }
    public static void main(String[] args) throws InterruptedException {

            ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap();
            map.put("count", 0);
            Thread[] threads = new Thread[10];

            for(int i = 0; i < 10; ++i) {
                threads[i] = new Thread(() -> {
                    for(int j = 0; j < 10000; ++j) {
                        // merge: 원자적으로 "기존값 + 1" 수행
                        // Integer::sum == (oldValue, newValue) -> oldValue + newValue
                        map.merge("count", 1, Integer::sum);
                    }

                });
            }

            for(Thread t : threads) {
                t.start();
            }

            for(Thread t : threads) {
                t.join();
            }

            System.out.println("[ConcurrentHashMap] 최종 count: " + String.valueOf(map.get("count")));
            System.out.println("예상값: 100000");
        }
}