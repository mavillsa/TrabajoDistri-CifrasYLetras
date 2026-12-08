package servidor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class PeticionWeb implements Runnable {
	private Socket s;

	public PeticionWeb(Socket s) {
		this.s = s;
	}
	// Lee la petición HTTP y responde con la página del ranking o con un 404
	public void run() {
		try(Socket socket = s;
				BufferedReader br = new BufferedReader(new InputStreamReader(socket.getInputStream()));
				OutputStream os = socket.getOutputStream()){

			String primeraLinea = br.readLine();
			if(primeraLinea == null) {
				return;
			}
			String linea = br.readLine();
			while(linea != null && !linea.isEmpty()) {
				linea = br.readLine();
			}

			String[] partes = primeraLinea.split(" ");
			String ruta = partes[1];

			String estado;
			String html;
			if(ruta.equals("/") || ruta.equals("/ranking")) {
				estado = "200 OK";
				html = paginaRanking();
			}else {
				estado = "404 Not Found";
				html = "<html><body><h1>404</h1><p>Pagina no encontrada</p></body></html>";
			}

			byte[] cuerpo = html.getBytes(StandardCharsets.UTF_8);
			String cabeceras = "HTTP/1.1 " + estado + "\r\n"
					+ "Content-Type: text/html; charset=UTF-8\r\n"
					+ "Content-Length: " + cuerpo.length + "\r\n"
					+ "Connection: close\r\n"
					+ "\r\n";
			os.write(cabeceras.getBytes(StandardCharsets.UTF_8));
			os.write(cuerpo);
			os.flush();

		}catch(IOException e) {
			e.printStackTrace();
		}
	}
	// Construye el HTML de la tabla del ranking
	public String paginaRanking() {
		List<String> listaranking = Ranking.leeRanking();
		String filas = "";
		for(int i = 0; i < listaranking.size(); i++) {
			String[] datos = listaranking.get(i).split(":");
			filas = filas + "<tr><td>" + (i + 1) + "</td><td>" + datos[0] + "</td><td>" + datos[1] + "</td><td>" + datos[2] + "</td><td>" + datos[3] + "</td></tr>";
		}
		if(listaranking.isEmpty()) {
			filas = "<tr><td colspan='5'>Todavía no se ha jugado ninguna partida</td></tr>";
		}
		return "<!DOCTYPE html><html><head><meta charset='UTF-8'>"
				+ "<meta http-equiv='refresh' content='5'>"
				+ "<title>Ranking Cifras y Letras</title>"
				+ "<style>"
				+ "body{font-family:Arial;background:#1d2b53;color:white;text-align:center;}"
				+ "table{margin:auto;border-collapse:collapse;min-width:500px;}"
				+ "th,td{padding:10px 20px;border-bottom:1px solid #4a5a8a;}"
				+ "th{background:#f4b400;color:#1d2b53;}"
				+ "tr:nth-child(2) td{color:#f4b400;font-weight:bold;}"
				+ "</style></head><body>"
				+ "<h1>Ranking de Cifras y Letras</h1>"
				+ "<table><tr><th>Posición</th><th>Jugador</th><th>Partidas</th><th>Ganadas</th><th>Puntos</th></tr>"
				+ filas
				+ "</table>"
				+ "<p>La página se actualiza sola cada 5 segundos</p>"
				+ "</body></html>";
	}
}