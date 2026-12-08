package servidor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;

public class LeerRespuesta implements Runnable {
    private BufferedReader br;
    private PrintWriter pw;
    private String nombre;
    private String mensaje;              
    private CyclicBarrier barrera;
    private List<String> orden;          
    private String respuesta = "";     

    public LeerRespuesta(BufferedReader br, PrintWriter pw, String nombre, String mensaje, CyclicBarrier barrera, List<String> orden) {
        this.br = br;
        this.pw = pw;
        this.nombre = nombre;  
        this.barrera = barrera;
        this.orden = orden;
        this.mensaje = mensaje;
    }
    // Espera en la barrera, manda la ronda al jugador y guarda su respuesta y su orden de llegada
    public void run() {
        try {
            barrera.await();                 
            pw.println(mensaje);
            String linea = br.readLine();
            if (linea != null) {              
                respuesta = linea;
                orden.add(nombre);            
            }
        } catch (IOException | InterruptedException | BrokenBarrierException e) {
            e.printStackTrace();
        }
    }
    // Devuelve la respuesta del jugador
    public String getRespuesta() {
        return respuesta;
    }
}