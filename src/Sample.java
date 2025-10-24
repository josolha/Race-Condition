public class Sample {
    static int count = 0;

    public Sample(){

    }

    public static void main(String[] args) throws InterruptedException {

       /*
       2개의 쓰레드로는 눈에 띄는 확인이 적음
        Thread t1 = new Thread(new Runnable() {
            public void run() {
                for (int i = 0; i < 10000; i++) {
                    count++;
                }
            }
        });

        Thread t2 = new Thread(new Runnable() {
            public void run() {
                for (int i = 0; i < 10000; i++) {
                    count++;
                }
            }
        });

        t1.start();
        t2.start();

        t1.join();
        t2.join();
        */
        Thread[] threads = new Thread[10];

        for (int i = 0; i < 10; i++) {
            threads[i] = new Thread(()->{
                for (int j = 0; j <10000 ; j++) {
                    count++;
                }
            });
        }
        for (Thread t : threads) {
            t.start();
        }
        for (Thread t : threads) {
            t.join();
        }
        System.out.println("Expected: 100000");
        System.out.println("Actual: " + count);
    }
}
