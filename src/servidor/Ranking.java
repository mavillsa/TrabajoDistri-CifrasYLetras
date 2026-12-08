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

	private static int getNumero(Element jugador, String etiqueta) {
		return Integer.parseInt(jugador.getElementsByTagName(etiqueta).item(0).getTextContent().trim());
	}

	private static void suma(Element jugador, String etiqueta, int cantidad) {
		int valor = getNumero(jugador, etiqueta) + cantidad;
		jugador.getElementsByTagName(etiqueta).item(0).setTextContent(String.valueOf(valor));
	}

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