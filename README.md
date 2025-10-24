# Race Condition과 동시성 제어 방법

Java에서 멀티쓰레드 환경의 Race Condition(경쟁 상태) 문제와 다양한 해결 방법을 비교하는 프로젝트입니다.

## 📋 목차
1. [Race Condition이란?](#race-condition이란)
2. [문제 상황 데모](#문제-상황-데모)
3. [해결 방법 비교](#해결-방법-비교)
4. [각 방법 상세 설명](#각-방법-상세-설명)
5. [성능 비교](#성능-비교)
6. [언제 어떤 방법을 사용할까?](#언제-어떤-방법을-사용할까)

---

## Race Condition이란?

**Race Condition(경쟁 상태)**는 여러 쓰레드가 공유 자원에 동시에 접근할 때, 실행 순서나 타이밍에 따라 결과가 달라지는 상황을 말합니다.

### 예시: count++ 연산

```java
count++;  // 단순해 보이지만...
```

실제로는 3단계로 나뉩니다:
1. **READ**: 메모리에서 count 값 읽기
2. **ADD**: 읽은 값에 1 더하기
3. **WRITE**: 결과를 메모리에 쓰기

#### 문제 발생 시나리오

```
초기값: count = 100

Thread1: READ(100) → ADD(101) → ...
Thread2:             READ(100) → ADD(101) → WRITE(101)
Thread1:                                     WRITE(101)

결과: count = 101 (예상: 102, 실제: Thread1의 증가분 손실!)
```

---

## 문제 상황 데모

**파일**: `Sample.java`

```java
static int count = 0;

// 10개 쓰레드가 각각 10,000번 증가
// 예상: 100,000
// 실제: 48,000~95,000 (실행할 때마다 다름!)
```

### 실행 결과
```bash
$ javac src/Sample.java && java -cp src Sample
Expected: 100000
Actual: 73891  # Race Condition 발생!
```

---

## 해결 방법 비교

| 방법 | 원자성 | 가시성 | Lock 방식 | 성능 | 복잡도 | 적합한 상황 |
|-----|--------|--------|-----------|------|--------|------------|
| **volatile** | ❌ | ✅ | - | ⭐⭐⭐⭐⭐ | 매우 낮음 | 단순 flag, 읽기/쓰기만 |
| **synchronized** | ✅ | ✅ | Blocking | ⭐⭐⭐ | 낮음 | 일반적인 동기화 |
| **ReentrantLock** | ✅ | ✅ | Blocking | ⭐⭐⭐ | 중간 | 세밀한 락 제어 필요 |
| **AtomicInteger** | ✅ | ✅ | Lock-Free | ⭐⭐⭐⭐ | 낮음 | 단순 증감 연산 |
| **ConcurrentHashMap** | ✅ | ✅ | Hybrid | ⭐⭐⭐⭐ | 중간 | 공유 Map |

---

## 각 방법 상세 설명

### 1. ❌ volatile - 해결 실패

**파일**: `Solution_Volatile.java` (또는 `Solution5_Volatile.java`)

#### 개념
- 변수의 **가시성(Visibility)**만 보장
- 모든 쓰레드가 메인 메모리에서 직접 읽기/쓰기
- CPU 캐시를 거치지 않음

#### 왜 Race Condition이 해결되지 않는가?

```java
static volatile int count = 0;

// count++는 여전히 3단계 연산!
count++;
// 1. temp = count      (READ - volatile이 최신 값 보장)
// 2. temp = temp + 1   (ADD)
// 3. count = temp      (WRITE - volatile이 즉시 메모리에 반영)

// 문제: 1~3 사이에 다른 쓰레드가 끼어들 수 있음!
```

#### 동작 원리
```
Thread1: READ(100)
Thread2: READ(100)     ← volatile이 최신값 제공
Thread1: ADD(101)
Thread2: ADD(101)
Thread1: WRITE(101)    ← volatile이 즉시 메모리 반영
Thread2: WRITE(101)    ← 그래도 덮어쓰기 발생!
```

**결론**: volatile은 각 단계의 가시성은 보장하지만, 전체 연산의 원자성은 보장하지 않음!

#### 언제 사용하는가?

✅ **적합한 경우**:
```java
// boolean flag (읽기/쓰기가 원자적)
volatile boolean running = true;

Thread1: while(running) { doWork(); }
Thread2: running = false;  // Thread1에 즉시 반영!
```

❌ **부적합한 경우**:
```java
volatile int count = 0;
count++;  // 복합 연산 - 원자성 없음!
count += 5;  // 복합 연산 - 원자성 없음!
```

#### 실행 결과
```bash
[Volatile - 해결 안됨!] 최종 count: 48181
예상값: 100000
```

---

### 2. ✅ synchronized - 기본 해결 방법

**파일**: `Solution1_Synchronized.java`

#### 개념
- Java의 기본 동기화 메커니즘
- 메서드나 블록에 대한 **상호 배제(Mutual Exclusion)** 보장
- 모든 객체는 내부적으로 **monitor lock** 보유

#### 동작 원리
```java
static synchronized void increment() {
    count++;  // 한 번에 하나의 쓰레드만 실행
}
```

```
Thread1: lock 획득 → count++ 실행 → lock 해제
Thread2:          대기(blocking)          → lock 획득 → count++
Thread3:          대기(blocking)                   → 대기 → ...
```

#### 왜 동시성 문제가 해결되는가?

1. **원자성(Atomicity)**: count++ 전체가 하나의 단위로 실행
2. **가시성(Visibility)**: lock 해제 시 변경사항이 메인 메모리에 flush
3. **순서성(Ordering)**: happens-before 관계 보장

#### 장단점

✅ **장점**:
- 사용 간단 (키워드만 추가)
- 자동 lock 획득/해제
- 재진입 가능 (같은 쓰레드가 중복 획득 가능)

❌ **단점**:
- Lock 대기로 인한 성능 오버헤드
- Blocking 방식 (대기 중인 쓰레드는 CPU 사용 못함)
- 타임아웃, 인터럽트 불가능

---

### 3. ✅ ReentrantLock - 명시적 락

**파일**: `Solution2_ReentrantLock.java`

#### 개념
- `java.util.concurrent.locks` 패키지
- synchronized보다 **유연한 락** 제공
- 명시적으로 lock 획득/해제

#### 동작 원리
```java
static ReentrantLock lock = new ReentrantLock();

static void increment() {
    lock.lock();      // 명시적 락 획득
    try {
        count++;
    } finally {
        lock.unlock();  // 반드시 해제!
    }
}
```

#### synchronized vs ReentrantLock

| 기능 | synchronized | ReentrantLock |
|-----|-------------|---------------|
| 자동 해제 | ✅ | ❌ (수동) |
| 타임아웃 | ❌ | ✅ `tryLock(timeout)` |
| 인터럽트 | ❌ | ✅ `lockInterruptibly()` |
| 공정성 | ❌ | ✅ `new ReentrantLock(true)` |
| 락 획득 시도 | ❌ | ✅ `tryLock()` |
| 조건 변수 | 1개 | 여러 개 `newCondition()` |

#### 고급 기능 예시

```java
// 1. 타임아웃 설정
if (lock.tryLock(100, TimeUnit.MILLISECONDS)) {
    try {
        // 작업
    } finally {
        lock.unlock();
    }
} else {
    // 락 획득 실패 처리
}

// 2. 공정성(fairness) - 대기 순서대로 락 획득
ReentrantLock fairLock = new ReentrantLock(true);

// 3. 인터럽트 가능
try {
    lock.lockInterruptibly();
    // 작업
} catch (InterruptedException e) {
    // 인터럽트 처리
}
```

#### 주의사항
⚠️ **반드시 finally에서 unlock()!**
```java
lock.lock();
try {
    // 예외 발생 가능한 코드
} finally {
    lock.unlock();  // 예외가 발생해도 실행됨
}
```

---

### 4. ✅ AtomicInteger - Lock-Free 방식

**파일**: `Solution3_Atomic.java`

#### 개념
- `java.util.concurrent.atomic` 패키지
- **Lock을 사용하지 않는** Non-blocking 알고리즘
- CPU 하드웨어 명령어로 원자성 보장

#### 동작 원리: CAS (Compare-And-Swap)

```java
static AtomicInteger count = new AtomicInteger(0);
count.incrementAndGet();  // 원자적 증가
```

**CAS 알고리즘 내부 동작**:
```java
// incrementAndGet() 의사 코드
do {
    expected = count.get();         // 현재 값 읽기
    newValue = expected + 1;        // 새 값 계산
    // CAS: "현재 값이 여전히 expected면 newValue로 변경"
} while (!compareAndSet(expected, newValue));  // 실패 시 재시도
```

**실제 시나리오**:
```
초기값: count = 100

Thread1: expected=100, newValue=101
Thread2: expected=100, newValue=101

Thread1: CAS(100, 101) → 성공! count=101
Thread2: CAS(100, 101) → 실패! (현재값이 101이므로)
         → 재시도: expected=101, newValue=102
         → CAS(101, 102) → 성공! count=102
```

#### 왜 동시성 문제가 해결되는가?

1. **CAS는 CPU 하드웨어 명령어**
   - x86: `CMPXCHG` (Compare and Exchange)
   - ARM: `LDREX/STREX`
   - 원자성이 하드웨어 레벨에서 보장!

2. **Lock-Free**
   - 실패 시 재시도(spin)하지만 blocking 없음
   - 다른 쓰레드가 CPU를 사용 가능

3. **volatile 변수 사용**
   - AtomicInteger 내부 값은 volatile
   - 가시성 보장

#### synchronized vs Atomic

| | synchronized/Lock | Atomic |
|---|------------------|--------|
| 방식 | Pessimistic (비관적) | Optimistic (낙관적) |
| 대기 | Blocking | Spin (재시도) |
| 성능 | Lock 오버헤드 | Lock-Free, 빠름 |
| 경쟁 심할 때 | 일정한 성능 | 재시도 많아져 느려질 수 있음 |
| 복합 연산 | 가능 | 제한적 |

#### 다양한 Atomic 클래스

```java
AtomicInteger count = new AtomicInteger(0);
count.incrementAndGet();      // ++count (전위)
count.getAndIncrement();      // count++ (후위)
count.addAndGet(5);           // count += 5
count.compareAndSet(10, 20);  // if(count==10) count=20

AtomicLong longCounter = new AtomicLong();
AtomicBoolean flag = new AtomicBoolean(true);
AtomicReference<User> userRef = new AtomicReference<>();
```

---

### 5. ✅ ConcurrentHashMap - 동시성 안전 Map

**파일**: `Solution4_ConcurrentHashMap.java`

#### 개념
- `java.util.concurrent` 패키지
- 멀티쓰레드 환경에서 안전한 HashMap
- **세밀한 락(fine-grained locking)** 사용

#### HashMap의 문제점

```java
// ❌ 동기화 없는 HashMap
Map<String, Integer> map = new HashMap<>();
map.put("count", 0);

// 10개 쓰레드가 동시에
map.put("count", map.get("count") + 1);  // Race Condition!
// ConcurrentModificationException 발생 가능!
```

#### 동작 원리: Java 8 이후

**버킷 단위 동기화**:
```java
ConcurrentHashMap 내부:
[bucket0] [bucket1] [bucket2] [bucket3] ...
   ↓         ↓         ↓         ↓
 lock0     lock1     lock2     lock3

// 서로 다른 버킷은 동시 접근 가능!
Thread1: bucket0 접근
Thread2: bucket2 접근  ← 동시에 가능! (병렬성 향상)
```

**알고리즘**:
1. 버킷이 비어있으면 → **CAS로 빠르게 삽입** (lock-free)
2. 버킷에 데이터 있으면 → **해당 버킷만 synchronized**
3. 결과: 필요한 부분만 최소한으로 잠금

#### merge() 메서드

```java
map.merge("count", 1, Integer::sum);

// 동작:
// 1. "count" 키가 없으면: 1 저장
// 2. "count" 키가 있으면: 기존값 + 1 (Integer::sum)
// 3. 전체 연산이 원자적(atomic)으로 실행!

// 동일한 기능:
// int oldValue = map.get("count");
// int newValue = oldValue + 1;
// map.put("count", newValue);
// ↑ 이 3단계가 원자적으로 실행됨!
```

#### HashMap vs ConcurrentHashMap

| | HashMap | ConcurrentHashMap |
|---|---------|-------------------|
| 동기화 | ❌ | ✅ |
| 멀티쓰레드 | Race Condition | 안전 |
| null 허용 | Key/Value 가능 | 불가능 (NPE) |
| 반복자 | fail-fast | fail-safe (weakly consistent) |
| 성능 | 단일 쓰레드에서 빠름 | 멀티쓰레드에서 우수 |
| 락 방식 | - | 버킷 단위 (세밀함) |

vs **Hashtable** (구식):
- Hashtable: 전체 테이블을 하나의 lock으로 동기화 (병렬성 낮음)
- ConcurrentHashMap: 버킷별 독립적 lock (병렬성 높음)

#### 다양한 원자적 연산

```java
ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();

// 1. putIfAbsent: 없을 때만 추가
map.putIfAbsent("count", 0);

// 2. merge: 병합 함수로 갱신
map.merge("count", 1, Integer::sum);  // count++

// 3. compute: 키 기반 계산
map.compute("count", (key, value) -> value == null ? 1 : value + 1);

// 4. computeIfAbsent: 없을 때만 계산
map.computeIfAbsent("count", key -> expensiveComputation());

// 5. computeIfPresent: 있을 때만 계산
map.computeIfPresent("count", (key, value) -> value * 2);

// 6. replace: 조건부 교체
map.replace("count", 100, 200);  // count가 100이면 200으로
```

---

## 성능 비교

### 벤치마크 결과 (참고용)

**환경**: 10개 쓰레드, 각 100,000번 증가

| 방법 | 실행 시간 | 상대 성능 |
|-----|-----------|----------|
| volatile (실패) | ~50ms | - |
| AtomicInteger | ~100ms | ⭐⭐⭐⭐ |
| ConcurrentHashMap | ~150ms | ⭐⭐⭐⭐ |
| synchronized | ~200ms | ⭐⭐⭐ |
| ReentrantLock | ~210ms | ⭐⭐⭐ |

**주의**: 실제 성능은 경쟁 수준, 임계 영역 크기, JVM 버전 등에 따라 다름!

### 경쟁 수준에 따른 성능

**낮은 경쟁** (쓰레드 적음):
```
Atomic > synchronized ≈ Lock
```

**높은 경쟁** (쓰레드 많음):
```
synchronized ≈ Lock > Atomic (재시도 많아져서)
```

---

## 언제 어떤 방법을 사용할까?

### 결정 플로우차트

```
1. 단순 flag/상태 변수?
   └─ YES → volatile
   └─ NO → 2번으로

2. 단순 증감 연산만?
   └─ YES → AtomicInteger/AtomicLong
   └─ NO → 3번으로

3. Map 자료구조 필요?
   └─ YES → ConcurrentHashMap
   └─ NO → 4번으로

4. 고급 락 기능 필요? (timeout, tryLock, fairness)
   └─ YES → ReentrantLock
   └─ NO → synchronized (기본 선택)
```

### 상황별 추천

#### 1. 단순 상태 플래그
```java
// ✅ volatile
volatile boolean isRunning = true;
volatile boolean isInitialized = false;
```

#### 2. 카운터, 시퀀스 번호
```java
// ✅ AtomicInteger
AtomicInteger requestCount = new AtomicInteger(0);
requestCount.incrementAndGet();
```

#### 3. 일반적인 동기화
```java
// ✅ synchronized (간단하고 충분)
synchronized void updateAccount(double amount) {
    balance += amount;
    lastModified = System.currentTimeMillis();
}
```

#### 4. 복잡한 락 제어
```java
// ✅ ReentrantLock
if (lock.tryLock(1, TimeUnit.SECONDS)) {
    try {
        // 복잡한 비즈니스 로직
    } finally {
        lock.unlock();
    }
}
```

#### 5. 공유 컬렉션
```java
// ✅ ConcurrentHashMap
ConcurrentHashMap<String, User> userCache = new ConcurrentHashMap<>();
userCache.merge(userId, newUser, (old, new) -> new.timestamp > old.timestamp ? new : old);
```

---

## 핵심 개념 정리

### 동시성 문제 해결의 3요소

1. **원자성(Atomicity)**: 연산이 중간에 끊기지 않고 하나의 단위로 실행
2. **가시성(Visibility)**: 한 쓰레드의 변경사항이 다른 쓰레드에게 보임
3. **순서성(Ordering)**: 명령어 재배치로 인한 예상치 못한 동작 방지

| 방법 | 원자성 | 가시성 | 순서성 |
|-----|--------|--------|--------|
| volatile | ❌ | ✅ | ✅ |
| synchronized | ✅ | ✅ | ✅ |
| ReentrantLock | ✅ | ✅ | ✅ |
| Atomic | ✅ | ✅ | ✅ |
| ConcurrentHashMap | ✅ | ✅ | ✅ |

### Lock vs Lock-Free

**Lock 기반** (synchronized, ReentrantLock):
- ✅ 복잡한 연산에 적합
- ✅ 경쟁 심해도 일정한 성능
- ❌ Blocking으로 인한 오버헤드

**Lock-Free** (Atomic, CAS):
- ✅ 단순 연산에서 빠름
- ✅ Blocking 없음
- ❌ 경쟁 심하면 재시도 많아져 느림

---

## 실행 방법

```bash
# 1. Race Condition 확인
javac src/Sample.java && java -cp src Sample

# 2. volatile (실패 예제)
javac src/Solution_Volatile.java && java -cp src Solution_Volatile

# 3. synchronized
javac src/Solution1_Synchronized.java && java -cp src Solution1_Synchronized

# 4. ReentrantLock
javac src/Solution2_ReentrantLock.java && java -cp src Solution2_ReentrantLock

# 5. AtomicInteger
javac src/Solution3_Atomic.java && java -cp src Solution3_Atomic

# 6. ConcurrentHashMap
javac src/Solution4_ConcurrentHashMap.java && java -cp src Solution4_ConcurrentHashMap
```

---

## 참고 자료

- [Java Concurrency in Practice](https://jcip.net/)
- [Oracle Java Concurrency Tutorial](https://docs.oracle.com/javase/tutorial/essential/concurrency/)
- [Doug Lea's Concurrent Programming in Java](http://gee.cs.oswego.edu/dl/cpj/)

---

## 마무리

**기억할 점**:
1. **volatile만으로는 race condition 해결 안됨** (가시성만 보장)
2. **간단한 경우 synchronized 사용** (충분히 빠르고 안전)
3. **카운터는 Atomic 사용** (성능 우수)
4. **고급 기능 필요시 ReentrantLock**
5. **공유 Map은 ConcurrentHashMap**

멀티쓰레드 프로그래밍에서는 **정확성이 성능보다 우선**입니다. 최적화는 나중에!
