package workers;

import java.io.DataOutputStream;
import java.io.IOException;

import utils.BQueue;
import utils.Mensagem;

public class Sender implements Runnable {
    
    private BQueue<Mensagem> q;
    private DataOutputStream dos;

    public Sender(BQueue<Mensagem> q, DataOutputStream dos) {
        this.q = q;
        this.dos = dos;
    }

    public void run() {

        Mensagem m = null;
        while(true) {

            try {
                m = this.q.get();
            }
            catch (InterruptedException ie) {
                System.out.println("Interrupted while waiting for a message to send");
            }

            try {
                m.serialize(dos);
            }
            catch (IOException ioe) {
                System.out.println("Failed to serialize a message");
            }
        }
    }
}
