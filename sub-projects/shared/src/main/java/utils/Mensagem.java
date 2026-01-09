package utils;

import java.io.DataOutputStream;
import java.io.IOException;

public interface Mensagem {
    public void serialize(DataOutputStream dos) throws IOException;
}
