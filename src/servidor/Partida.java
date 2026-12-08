package servidor;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Partida implements Runnable {
	private List<Socket> l;
	private static Set<String> diccionario = null;
	public Partida(List<Socket> s) {
		this.l=s;
	}
	public void run() {
	    List<BufferedReader> lbr = new ArrayList<>();
	    List<PrintWriter> lpw = new ArrayList<>();
	    List<String> listanombres = new ArrayList<>();
	    try {
	        for (Socket s : l) {
	            lbr.add(new BufferedReader(new InputStreamReader(s.getInputStream())));
	            lpw.add(new PrintWriter(s.getOutputStream(), true));
	        }

	        for (int i = 0; i < lbr.size(); i++) {
	            String nombre = lbr.get(i).readLine().substring(7);
	            listanombres.add(nombre);
	        }

	        for (int k = 0; k < lpw.size(); k++) {
	            lpw.get(k).println("EMPIEZA " + String.join(",", listanombres));
	        }

	        List<Integer> puntosLetras = rondaLetras(lbr, lpw, listanombres);
	        List<Integer> puntosCifras = rondaCifras(lbr, lpw, listanombres);

	        List<String> totales = new ArrayList<>();
	        List<Integer> listatotales = new ArrayList<>();
	        for (int i = 0; i < listanombres.size(); i++) {
	            int total = puntosLetras.get(i) + puntosCifras.get(i);
	            totales.add(listanombres.get(i) + ":" + total);
	            listatotales.add(total);
	        }

	        String fin = String.join(" ", totales);
	        for (int k = 0; k < lpw.size(); k++) {
	            lpw.get(k).println("FINPARTIDA " + fin);
	        }

	        Ranking.actualizaRanking(listanombres, listatotales);
	        String ranking = String.join(" ", Ranking.leeRanking());
	        for (int k = 0; k < lpw.size(); k++) {
	            lpw.get(k).println("RANKING " + ranking);
	        }

	    } catch (IOException e) {
	        e.printStackTrace();
	    } finally {
	        for (Socket s : l) {
	            try {
	                s.close();
	            } catch (IOException e) {
	                e.printStackTrace();
	            }
	        }
	    }
	}
	// Genera 4 vocales y 5 consonantes al azar separadas por comas
	public String generaLetras() {
		String vocales = "AEIOU";
		String consonantes = "BCDFGHJLMNÑPQRSTVZ"; //He quitado algunas para facilitar el juego 
		List<String> lista = new ArrayList<>();
		Random r = new Random();
		for (int i = 0; i<4; i++) {
			int a = r.nextInt(vocales.length());
			char vocal = vocales.charAt(a);
			lista.add(String.valueOf(vocal));
		}
		for (int i = 0; i<5; i++) {
			int k = r.nextInt(consonantes.length());
			char cons = consonantes.charAt(k);
			lista.add(String.valueOf(cons));
		}
		String letras = lista.get(0);
		for(int i = 1; i<lista.size(); i++) {
			letras = letras + ", " + lista.get(i);
		}
		return letras;
	}
	// Comprueba que la palabra se forma con las letras dadas usando cada una una sola vez
	public Boolean compruebaPalabra(String palabra, String letras) {
		String[] listaletras;
		listaletras = letras.split(",");
		List<String> lista = new ArrayList<>();
		for(int i = 0; i<listaletras.length; i++) {
			lista.add(listaletras[i].trim());
		}
		String palabraMayus = palabra.toUpperCase();
		for(int k=0; k<palabraMayus.length(); k++) {
			String letra = String.valueOf(palabraMayus.charAt(k));
			if(lista.contains(letra)) {
					lista.remove(letra);
			}
			else {
				return false;
			}		
		}
		return true;
	}
	// Genera 6 números al azar y el objetivo (en la última posición)
	public int[] generaNumeros() {
		int[] listaNum = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 25, 50, 75, 100};
		Random r = new Random();
		List<Integer> listaFin = new ArrayList<>();
		Integer objetivo= r.nextInt(899)+101;
		for(int i=0; i<6; i++) {
			int k = r.nextInt(listaNum.length);
			Integer numero = Integer.valueOf(listaNum[k]);
			listaFin.add(numero);
		}
		int[] lista=new int[7];
		for(int k =0; k<listaFin.size(); k++) {
			lista[k]=listaFin.get(k);
		}
		lista[listaFin.size()]=objetivo;
		return lista;
	}
	// Juega la ronda de letras a la vez para todos y devuelve los puntos de cada jugador
	public List<Integer> rondaLetras(List<BufferedReader> lbr, List<PrintWriter> lpw, List<String> listanombres) throws IOException{
		String letras = generaLetras();
		List<String> listapalabras = new ArrayList<>();
		List<Integer> listapuntos = new ArrayList<>();
		List<String> listaresultado = new ArrayList<>();
		CyclicBarrier barrera = new CyclicBarrier(lbr.size());
		List<String> orden = Collections.synchronizedList(new ArrayList<>());
		List<LeerRespuesta> tareas = new ArrayList<>();
		List<Thread> hilos = new ArrayList<>();

		for(int k =0; k<lpw.size(); k++) {
			LeerRespuesta t = new LeerRespuesta(lbr.get(k), lpw.get(k), listanombres.get(k), "LETRAS " + letras, barrera, orden);
			Thread h = new Thread(t);
			h.start();
			tareas.add(t);
			hilos.add(h);
		}
		for(int k =0; k<hilos.size(); k++) {
			try {
				hilos.get(k).join();
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
		for(int i = 0; i< lbr.size(); i++) {
			String respuesta = tareas.get(i).getRespuesta();
			String palabra = "";
			if(respuesta.startsWith("PALABRA ")) {
				palabra = respuesta.substring(8);
			}
			if(!compruebaPalabra(palabra, letras)) {
				listapalabras.add("");
				lpw.get(i).println("Palabra erronea");
			}else if(!existePalabra(palabra)) {
				listapalabras.add("");
				lpw.get(i).println("La palabra " + palabra + " no existe");
			}else {
				listapalabras.add(palabra);
			}

		}
		for(int i = 0; i< lbr.size(); i++) {
			int puntos = listapalabras.get(i).length();
			if(!orden.isEmpty() && orden.get(0).equals(listanombres.get(i)) && puntos > 0) {
				puntos++;
			}
			listapuntos.add(puntos);
		}
		for(int k =0; k<lpw.size(); k++) {
			listaresultado.add(listanombres.get(k) + ":" + listapalabras.get(k) + ":" + listapuntos.get(k));
		}
		String resultado = String.join(" ", listaresultado);
		for(int k =0; k<lpw.size(); k++) {
			lpw.get(k).println("RESULTADO " + resultado);
		}
	return listapuntos;
	}
	// Juega la ronda de cifras a la vez para todos, calcula la solución en paralelo y devuelve los puntos
	public List<Integer> rondaCifras(List<BufferedReader> lbr, List<PrintWriter> lpw, List<String> listanombres) throws IOException{


		int[] cifras = generaNumeros();
		List<Integer> listanumeros = new ArrayList<>();
		List<String> listacifras = new ArrayList<>();
		List<Integer> listapuntos = new ArrayList<>();
		List<String> listaresultado = new ArrayList<>();
		CyclicBarrier barrera = new CyclicBarrier(lbr.size());
		List<String> orden = Collections.synchronizedList(new ArrayList<>());
		List<LeerRespuesta> tareas = new ArrayList<>();
		List<Thread> hilos = new ArrayList<>();

		for (int i =0; i<cifras.length-1; i++) {
				listacifras.add(String.valueOf(cifras[i]));
		}
		Integer obj = cifras[cifras.length-1];
		ExecutorService poolSolucion = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
		List<Future<Solucion>> futuros = new ArrayList<>();
		for(int i = 0; i < 6; i++) {
			for(int j = i + 1; j < 6; j++) {
				futuros.add(poolSolucion.submit(new BuscaSolucion(cifras, i, j, obj)));
			}
		}
		for(int k =0; k<lpw.size(); k++) {
			LeerRespuesta t = new LeerRespuesta(lbr.get(k), lpw.get(k), listanombres.get(k), "CIFRAS "  + String.join(",", listacifras) + " OBJETIVO " + obj, barrera, orden);
			Thread h = new Thread(t);
			h.start();
			tareas.add(t);
			hilos.add(h);
		}
		for(int k =0; k<hilos.size(); k++) {
			try {
				hilos.get(k).join();
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
		for (int i = 0; i < lbr.size(); i++) {
			String respuesta = tareas.get(i).getRespuesta();
			int num = 0;
			if(respuesta.startsWith("NUMERO ")) {
				try {
					num = Integer.parseInt(respuesta.substring(7).trim());
				} catch (NumberFormatException e) {
					num = 0;
					lpw.get(i).println("Numero erroneo");
				}
			}
			listanumeros.add(num);                 

			int distancia = Math.abs(obj - num);
			int puntos = 0;                        
			if (distancia == 0) {
			     puntos = 10;
			} else if (distancia <= 5) {
			     puntos = 7;
			} else if (distancia <= 10) {
			     puntos = 5;
			}
			if(!orden.isEmpty() && orden.get(0).equals(listanombres.get(i)) && puntos > 0) {
				puntos++;
			}
			listapuntos.add(puntos);               
		}
		for(int k =0; k<lpw.size(); k++) {
			listaresultado.add(listanombres.get(k) + ":" + listanumeros.get(k) + ":" + listapuntos.get(k));
		}
		String resultado = String.join(" ", listaresultado);
		Solucion mejor = mejorSolucion(futuros, cifras, obj);
		poolSolucion.shutdown();
		for(int k =0; k<lpw.size(); k++) {
			lpw.get(k).println("RESULTADO " + resultado);
			lpw.get(k).println("SOLUCION " + mejor.getValor() + " = " + mejor.getExpresion());
		}
		return listapuntos;

	}
	// Carga el diccionario una sola vez, compartido por todas las partidas
	public static synchronized Set<String> cargaDiccionario() {
		if(diccionario == null) {
			diccionario = new HashSet<>();
			try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream("palabras.txt"), StandardCharsets.UTF_8))){
				String linea;
				while((linea = br.readLine()) != null) {
					diccionario.add(linea.trim());
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
			System.out.println("Diccionario cargado: " + diccionario.size() + " palabras");
		}
		return diccionario;
	}
	// Pasa la palabra a minúsculas y le quita las tildes
	public String quitaTildes(String palabra) {
		palabra = palabra.toLowerCase();
		palabra = palabra.replace("á", "a").replace("é", "e").replace("í", "i").replace("ó", "o").replace("ú", "u").replace("ü", "u");
		return palabra;
	}
	// Comprueba si la palabra existe en el diccionario
	public boolean existePalabra(String palabra) {
		return cargaDiccionario().contains(quitaTildes(palabra));
	}
	// Recoge los resultados de los hilos del solucionador y se queda con el más cercano al objetivo
	public Solucion mejorSolucion(List<Future<Solucion>> futuros, int[] cifras, int obj) {
		Solucion mejor = new Solucion(cifras[0], String.valueOf(cifras[0]));
		for(int i = 0; i < 6; i++) {
			if(Math.abs(obj - cifras[i]) < Math.abs(obj - mejor.getValor())) {
				mejor = new Solucion(cifras[i], String.valueOf(cifras[i]));
			}
		}
		for(int k = 0; k < futuros.size(); k++) {
			try {
				Solucion s = futuros.get(k).get();
				if(Math.abs(obj - s.getValor()) < Math.abs(obj - mejor.getValor())) {
					mejor = s;
				}
			} catch (InterruptedException | ExecutionException e) {
				e.printStackTrace();
			}
		}
		return mejor;
	}
}