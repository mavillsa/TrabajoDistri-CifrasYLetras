package servidor;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

public class Ranking {
	private static final String fichero = "ranking.xml";
	// Suma la partida, los puntos y las victorias de cada jugador en ranking.xml
	public static synchronized void actualizaRanking(List<String> listanombres, List<Integer> listatotales) {
		try {
			DocumentBuilder db = DocumentBuilderFactory.newInstance().newDocumentBuilder();
			Document doc;
			File f = new File(fichero);
			if(f.exists()) {
				doc = db.parse(f);
				quitaEspacios(doc.getDocumentElement());
			}else {
				doc = db.newDocument();
				doc.appendChild(doc.createElement("ranking"));
			}
			Element raiz = doc.getDocumentElement();

			int maximo = 0;
			for(int i = 0; i < listatotales.size(); i++) {
				if(listatotales.get(i) > maximo) {
					maximo = listatotales.get(i);
				}
			}

			for(int i = 0; i < listanombres.size(); i++) {
				Element jugador = buscaJugador(doc, listanombres.get(i));
				if(jugador == null) {
					jugador = doc.createElement("jugador");
					jugador.setAttribute("nombre", listanombres.get(i));
					Element partidas = doc.createElement("partidas");
					partidas.setTextContent("0");
					Element ganadas = doc.createElement("ganadas");
					ganadas.setTextContent("0");
					Element puntos = doc.createElement("puntos");
					puntos.setTextContent("0");
					jugador.appendChild(partidas);
					jugador.appendChild(ganadas);
					jugador.appendChild(puntos);
					raiz.appendChild(jugador);
				}
				suma(jugador, "partidas", 1);
				suma(jugador, "puntos", listatotales.get(i));
				if(listatotales.get(i) == maximo && maximo > 0) {
					suma(jugador, "ganadas", 1);
				}
			}

			Transformer t = TransformerFactory.newInstance().newTransformer();
			t.setOutputProperty(OutputKeys.INDENT, "yes");
			t.transform(new DOMSource(doc), new StreamResult(f));

		} catch (ParserConfigurationException | SAXException | IOException | TransformerException e) {
			e.printStackTrace();
		}
	}
	// Lee ranking.xml y devuelve los jugadores ordenados por puntos
	public static synchronized List<String> leeRanking() {
		List<String> listaranking = new ArrayList<>();
		try {
			File f = new File(fichero);
			if(!f.exists()) {
				return listaranking;
			}
			DocumentBuilder db = DocumentBuilderFactory.newInstance().newDocumentBuilder();
			Document doc = db.parse(f);
			NodeList nl = doc.getElementsByTagName("jugador");
			List<Element> jugadores = new ArrayList<>();
			for(int i = 0; i < nl.getLength(); i++) {
				jugadores.add((Element) nl.item(i));
			}
			jugadores.sort((a, b) -> getNumero(b, "puntos") - getNumero(a, "puntos"));
			for(int i = 0; i < jugadores.size(); i++) {
				Element j = jugadores.get(i);
				listaranking.add(j.getAttribute("nombre") + ":" + getNumero(j, "partidas") + ":" + getNumero(j, "ganadas") + ":" + getNumero(j, "puntos"));
			}
		} catch (ParserConfigurationException | SAXException | IOException e) {
			e.printStackTrace();
		}
		return listaranking;
	}
	// Busca un jugador en el XML por su nombre (null si no está)
	private static Element buscaJugador(Document doc, String nombre) {
		NodeList nl = doc.getElementsByTagName("jugador");
		for(int i = 0; i < nl.getLength(); i++) {
			Element e = (Element) nl.item(i);
			if(e.getAttribute("nombre").equals(nombre)) {
				return e;
			}
		}
		return null;
	}
	// Devuelve el número que hay dentro de una etiqueta del jugador
	private static int getNumero(Element jugador, String etiqueta) {
		return Integer.parseInt(jugador.getElementsByTagName(etiqueta).item(0).getTextContent().trim());
	}
	// Suma una cantidad al número de una etiqueta del jugador
	private static void suma(Element jugador, String etiqueta, int cantidad) {
		int valor = getNumero(jugador, etiqueta) + cantidad;
		jugador.getElementsByTagName(etiqueta).item(0).setTextContent(String.valueOf(valor));
	}
	// Quita los espacios en blanco del XML para que no se acumulen al reescribirlo
	private static void quitaEspacios(Element e) {
		NodeList hijos = e.getChildNodes();
		for(int i = hijos.getLength() - 1; i >= 0; i--) {
			Node n = hijos.item(i);
			if(n.getNodeType() == Node.TEXT_NODE && n.getTextContent().trim().isEmpty()) {
				e.removeChild(n);
			}else if(n.getNodeType() == Node.ELEMENT_NODE) {
				quitaEspacios((Element) n);
			}
		}
	}
}