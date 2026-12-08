package servidor;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ServidorWeb implements Runnable {
	private int puerto;

	public ServidorWeb(int puerto) {
		this.puerto = puerto;
	}

	public void run() {
		ExecutorService pool = Executors.newCachedThreadPool();
		try(ServerSocket ss = new ServerSocket(puerto)){
			System.out.println("Web del ranking en http://localhost:" + puerto);
			while(true) {
				Socket s = ss.accept();
				pool.execute(new PeticionWeb(s));
			}
		}catch(IOException e) {
			e.printStackTrace();
		}finally {
			pool.shutdown();
		}
	}
}