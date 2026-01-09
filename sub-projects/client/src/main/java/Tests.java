public class Tests {
    public static void main(String[] args) {
        
        FacadeInterface facade = new ClienteFacade();
        boolean registo = facade.registar("marco", "marco");
        System.out.println(registo);
    
        facade = new ClienteFacade();
        registo = facade.registar("marco", "ola");
        System.out.println(registo);

        facade = new ClienteFacade();
        registo = facade.registar("admin", "aaa");
        System.out.println(registo);

        facade = new ClienteFacade();
        registo = facade.registar("joao", "12345");
        System.out.println(registo);
    }
}
