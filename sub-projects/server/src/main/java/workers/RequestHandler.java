package workers;

import java.util.ArrayList;
import java.util.List;

import utils.BQueue;
import utils.Evento;
import utils.Mensagem;
import utils.Request;
import utils.Resposta;

public class RequestHandler implements Runnable {
    
    private BQueue<Mensagem> requests;

    public RequestHandler(BQueue<Mensagem> requests) {
        this.requests = requests;
    }
    
    public void run() {

        Request req = null;
        Resposta ans = null;
        while(true) {

            try {
                req = (Request) this.requests.get();
            }
            catch (InterruptedException ie) {
                return;
            }

            ans = processaPedido(req);

            try {
                req.sendQueue.put(ans);
            }
            catch (InterruptedException ie) {
                return;
            }
        }
    }

    private static Resposta processaPedido(Request req) {
        Resposta ans = null;

        // TODO: interagir com os gestores de informação para obter as respostas aos pedidos
        boolean b;
        int i;
        double d;
        List<Evento> l;
        String s;

        switch (req.tipo) {
            case 3:
                // return void
                ans = new Resposta(req.tipo, req.id, true, false, 0, 0, null, null);
                break;

            case 4:
                // return void
                ans = new Resposta(req.tipo, req.id, true, false, 0, 0, null, null);
                break;

            case 5:
                i = 42;
                ans = new Resposta(req.tipo, req.id, true, false, i, 0, null, null);
                break;
                
            case 6:
                d = 4.2;
                ans = new Resposta(req.tipo, req.id, true, false, 0, d, null, null);
                break;

            case 7:
                d = 4.2;
                ans = new Resposta(req.tipo, req.id, true, false, 0, d, null, null);
                break;

            case 8:
                d = 4.2;
                ans = new Resposta(req.tipo, req.id, true, false, 0, d, null, null);
                break;

            case 9:
                l = new ArrayList<Evento>();
                ans = new Resposta(req.tipo, req.id, true, false, 0, 0, l, null);
                break;

            case 10:
                b = false;
                ans = new Resposta(req.tipo, req.id, true, b, 0, 0, null, null);
                break;

            case 11:
                s = "whey";
                ans = new Resposta(req.tipo, req.id, true, false, 0, 0, null, s);
                break;
        
            default:
                System.out.println("Tipo desconhecido de request detetado");
                break;
        }

        return ans;
    }
}
