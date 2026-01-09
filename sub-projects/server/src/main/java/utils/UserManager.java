package utils;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class UserManager {
    
    private Map<String, String> users;
    private ReadWriteLock l;

    public UserManager() {
        this.users = new HashMap<>();
        this.l = new ReentrantReadWriteLock();
    }

    /**
     * Adiciona um user 
     * 
     * @param username
     * @param password
     *
     * @return false se o user já existe, true otherwise
     */
    public boolean addUser(String username, String password) {
        this.l.writeLock().lock();

        try {
            if(this.users.containsKey(username)) {
                return false;
            }
            else {
                this.users.put(username, password);
                return true;
            }
        }
        finally {
            this.l.writeLock().unlock();
        }
    }

    /**
     * Valida o acesso de um user
     *
     * @param username
     * @param password
     * 
     * @return true se é válido, false se o username não existe ou password não bate certo
     */
    public boolean validaAcesso(String username, String password) {
        this.l.readLock().lock();

        try {
            String p = this.users.get(username);

            if(p == null) return false;

            if(p.equals(password)) return true;

            return false;
        }
        finally {
            this.l.readLock().unlock();
        }
    }

    public boolean exists(String username) {
        this.l.readLock().lock();

        try {
            return this.users.containsKey(username);
        }
        finally {
            this.l.readLock().unlock();
        }
    }
}
