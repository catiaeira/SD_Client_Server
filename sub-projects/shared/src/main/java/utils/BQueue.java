package utils;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class BQueue<T> {
    
    private final int maxSize;
    private int currentSize;
    private Deque<T> queue;
    private Lock lock;
    private Condition empty;
    private Condition full;

    public BQueue(int maxSize) {
        this.maxSize = maxSize;
        this.currentSize = 0;
        this.queue = new ArrayDeque<T>();
        this.lock = new ReentrantLock();
        this.empty = this.lock.newCondition();
        this.full = this.lock.newCondition();
    }

    public void put(T element) throws InterruptedException {
        this.lock.lock();
        try {
            while(this.currentSize == this.maxSize) {
                this.full.await();
            }
            boolean wasEmpty = this.currentSize == 0;
            this.queue.add(element);
            this.currentSize++;
            if(wasEmpty) this.empty.signal();
        }
        finally {
            this.lock.unlock();
        }
    }

    public T get() throws InterruptedException {
        this.lock.lock();
        try {
            while (this.currentSize == 0) {
                this.empty.await();
            }
            boolean wasFull = this.currentSize == this.maxSize;
            this.currentSize--;
            T element = this.queue.poll();
            if(wasFull) this.full.signal();
            return element;
        }
        finally {
            this.lock.unlock();
        }
    }
}
