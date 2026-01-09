package workers;

import java.util.ArrayList;
import java.util.List;

import Cache.AgregacaoCache;
import utils.Agregacao;
import utils.BQueue;
import utils.Evento;
import utils.Mensagem;
import utils.Request;
import utils.Resposta;

public class RequestHandler implements Runnable {
    
    private BQueue<Mensagem> requests;
    private AgregacaoCache agregacaoCache;

    public RequestHandler(BQueue<Mensagem> requests, AgregacaoCache agregacaoCache) {
        this.requests = requests;
        this.agregacaoCache = agregacaoCache;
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

            ans = this.processaPedido(req);

            try {
                req.sendQueue.put(ans);
            }
            catch (InterruptedException ie) {
                return;
            }
        }
    }

    private Resposta processaPedido(Request req) {
        Resposta ans = null;

        // TODO: interagir com os gestores de informação para obter as respostas aos pedidos
        Agregacao a = null;

        switch (req.tipo) {
            case 3:
                this.agregacaoCache.serieCache.addEvento(new Evento(req.s1, req.i, req.d));
                // return void
                ans = new Resposta(req.tipo, req.id, true, false, 0, 0, null, null);
                break;

            case 4:
                this.agregacaoCache.serieCache.incrementDay();
                // return void
                ans = new Resposta(req.tipo, req.id, true, false, 0, 0, null, null);
                break;

            case 5:
                a = this.agregacaoCache.getOuCalculaAgregacao(req.i, req.s1);
                ans = new Resposta(req.tipo, req.id, true, false, a.quantidade, 0, null, null);
                break;
                
            case 6:
                a = this.agregacaoCache.getOuCalculaAgregacao(req.i, req.s1);
                ans = new Resposta(req.tipo, req.id, true, false, a.numVendas, 0, null, null);
                break;

            case 7:
                a = this.agregacaoCache.getOuCalculaAgregacao(req.i, req.s1);
                ans = new Resposta(req.tipo, req.id, true, false, 0, a.precoMedio, null, null);
                break;

            case 8:
                a = this.agregacaoCache.getOuCalculaAgregacao(req.i, req.s1);
                ans = new Resposta(req.tipo, req.id, true, false, 0, a.precoMax, null, null);
                break;

            case 9:
                List<Evento> l = new ArrayList<Evento>();
                ans = new Resposta(req.tipo, req.id, true, false, 0, 0, l, null);
                break;

            case 10:
                boolean b = false;
                ans = new Resposta(req.tipo, req.id, true, b, 0, 0, null, null);
                break;

            case 11:
                String s = "nada";
                ans = new Resposta(req.tipo, req.id, true, false, 0, 0, null, s);
                break;
        
            default:
                System.out.println("Tipo desconhecido de request detetado");
                break;
        }

        return ans;
    }
}
