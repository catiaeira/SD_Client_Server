package workers;

import java.io.DataInputStream;
import java.io.IOException;

import utils.Demultiplexer;
import utils.Resposta;

public class ClientReceiver implements Runnable {
    
    private Demultiplexer demultiplexer;
    private DataInputStream dis;

    public ClientReceiver(Demultiplexer demultiplexer, DataInputStream dis) {
        this.demultiplexer = demultiplexer;
        this.dis = dis;
    }

    public void run() {
        Resposta r = null;
        while(true) {

            try {
                r = Resposta.deserialize(dis);
            }
            catch (IOException ioe) {
                System.out.println("Failed to serialize");
                break;
            }

            this.demultiplexer.put(r);
        }
    }
}
