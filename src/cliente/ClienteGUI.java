package cliente;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class ClienteGUI extends JFrame {
	private static final Color AZUL = new Color(29, 43, 83);
	private static final Color AZUL_CLARO = new Color(52, 72, 130);
	private static final Color AMARILLO = new Color(244, 180, 0);
	private static final int TIEMPO_LETRAS = 30;
	private static final int TIEMPO_CIFRAS = 45;

	private String nombre;
	private Socket s;
	private PrintWriter pw;
	private String tipoRonda = "";
	private int segundos;
	private Timer temporizador;

	private JLabel lblJugadores;
	private JLabel lblEstado;
	private JLabel lblObjetivo;
	private JPanel panelFichas;
	private JProgressBar barraTiempo;
	private JTextField txtRespuesta;
	private JButton btnEnviar;
	private JTextArea areaMarcador;

	public ClienteGUI(String nombre) {
		this.nombre = nombre;
		construyeVentana();
	}

	// Crea todos los componentes de la ventana
	private void construyeVentana() {
		setTitle("Cifras y Letras - " + nombre);
		setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
		setSize(800, 600);
		setLocationRelativeTo(null);

		JPanel principal = new JPanel(new BorderLayout(10, 10));
		principal.setBackground(AZUL);
		principal.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

		// Arriba: jugadores y estado
		JPanel arriba = new JPanel(new GridLayout(2, 1));
		arriba.setOpaque(false);
		lblJugadores = creaEtiqueta("Jugador: " + nombre, 16, Color.WHITE);
		lblEstado = creaEtiqueta("Conectando...", 26, AMARILLO);
		arriba.add(lblJugadores);
		arriba.add(lblEstado);
		principal.add(arriba, BorderLayout.NORTH);

		// Centro: fichas, objetivo y tiempo
		JPanel centro = new JPanel(new BorderLayout(10, 10));
		centro.setOpaque(false);
		panelFichas = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
		panelFichas.setOpaque(false);
		lblObjetivo = creaEtiqueta(" ", 48, Color.WHITE);
		barraTiempo = new JProgressBar();
		barraTiempo.setStringPainted(true);
		barraTiempo.setString(" ");
		barraTiempo.setForeground(AMARILLO);
		barraTiempo.setFont(new Font("Arial", Font.BOLD, 14));
		centro.add(panelFichas, BorderLayout.NORTH);
		centro.add(lblObjetivo, BorderLayout.CENTER);
		centro.add(barraTiempo, BorderLayout.SOUTH);
		principal.add(centro, BorderLayout.CENTER);

		// Abajo: respuesta y marcador
		JPanel abajo = new JPanel(new BorderLayout(10, 10));
		abajo.setOpaque(false);
		JPanel panelRespuesta = new JPanel(new BorderLayout(10, 0));
		panelRespuesta.setOpaque(false);
		txtRespuesta = new JTextField();
		txtRespuesta.setFont(new Font("Arial", Font.BOLD, 24));
		btnEnviar = new JButton("Enviar");
		btnEnviar.setFont(new Font("Arial", Font.BOLD, 18));
		btnEnviar.setBackground(AMARILLO);
		panelRespuesta.add(txtRespuesta, BorderLayout.CENTER);
		panelRespuesta.add(btnEnviar, BorderLayout.EAST);
		areaMarcador = new JTextArea(7, 40);
		areaMarcador.setEditable(false);
		areaMarcador.setFont(new Font("Monospaced", Font.PLAIN, 14));
		areaMarcador.setBackground(AZUL_CLARO);
		areaMarcador.setForeground(Color.WHITE);
		JScrollPane scroll = new JScrollPane(areaMarcador);
		scroll.setBorder(BorderFactory.createLineBorder(AMARILLO));
		abajo.add(panelRespuesta, BorderLayout.NORTH);
		abajo.add(scroll, BorderLayout.CENTER);
		principal.add(abajo, BorderLayout.SOUTH);

		add(principal);
		activaRespuesta(false);

		btnEnviar.addActionListener(e -> enviaRespuesta());
		txtRespuesta.addActionListener(e -> enviaRespuesta());
		temporizador = new Timer(1000, e -> pasaSegundo());
		addWindowListener(new WindowAdapter() {
			public void windowClosing(WindowEvent e) {
				cierra();
			}
		});
	}

	// Conecta con el servidor y lanza el hilo que escucha sus mensajes
	public void conecta(String host, int puerto) {
		try {
			s = new Socket(host, puerto);
			BufferedReader br = new BufferedReader(new InputStreamReader(s.getInputStream()));
			pw = new PrintWriter(s.getOutputStream(), true);
			pw.println("NOMBRE " + nombre);
			lblEstado.setText("Esperando al rival...");

			Thread lector = new Thread(() -> {
				try {
					String linea = br.readLine();
					while(linea != null) {
						String mensaje = linea;
						SwingUtilities.invokeLater(() -> procesaMensaje(mensaje));
						linea = br.readLine();
					}
				} catch (IOException e) {
					// el socket se ha cerrado
				}
				SwingUtilities.invokeLater(() -> {
					temporizador.stop();
					activaRespuesta(false);
					barraTiempo.setString("Conexión cerrada");
				});
			});
			lector.start();
		} catch (IOException e) {
			JOptionPane.showMessageDialog(this, "No se puede conectar con el servidor", "Error", JOptionPane.ERROR_MESSAGE);
			System.exit(0);
		}
	}

	// Decide qué hacer con cada mensaje del protocolo
	private void procesaMensaje(String linea) {
		if(linea.startsWith("EMPIEZA ")) {
			lblJugadores.setText("Jugadores: " + linea.substring(8).replace(",", "  vs  "));
			escribe("¡Empieza la partida!");
		}else if(linea.startsWith("LETRAS ")) {
			empiezaRonda("LETRAS", linea.substring(7).split(", "), TIEMPO_LETRAS);
			lblObjetivo.setText(" ");
		}else if(linea.startsWith("CIFRAS ")) {
			String[] partes = linea.substring(7).split(" OBJETIVO ");
			empiezaRonda("CIFRAS", partes[0].split(","), TIEMPO_CIFRAS);
			lblObjetivo.setText(partes[1]);
		}else if(linea.startsWith("RESULTADO ")) {
			muestraResultado(linea.substring(10));
		}else if(linea.startsWith("SOLUCION ")) {
			escribe("  Mejor solución: " + linea.substring(9));
		}else if(linea.startsWith("FINPARTIDA ")) {
			muestraFinal(linea.substring(11));
		}else if(linea.startsWith("RANKING ")) {
			muestraRanking(linea.substring(8));
		}else {
			escribe("¡Ojo! " + linea);
		}
	}

	// Pone las fichas de la ronda, arranca el tiempo y deja escribir
	private void empiezaRonda(String tipo, String[] fichas, int tiempo) {
		tipoRonda = tipo;
		if(tipo.equals("LETRAS")) {
			lblEstado.setText("Ronda de letras: forma la palabra más larga");
		}else {
			lblEstado.setText("Ronda de cifras: acércate al número");
		}
		panelFichas.removeAll();
		for(int i = 0; i < fichas.length; i++) {
			panelFichas.add(creaFicha(fichas[i].trim()));
		}
		panelFichas.revalidate();
		panelFichas.repaint();

		segundos = tiempo;
		barraTiempo.setMaximum(tiempo);
		barraTiempo.setValue(tiempo);
		barraTiempo.setString(tiempo + " s");
		temporizador.restart();

		txtRespuesta.setText("");
		activaRespuesta(true);
		txtRespuesta.requestFocusInWindow();
	}

	// Resta un segundo y, si se acaba el tiempo, envía lo que haya escrito
	private void pasaSegundo() {
		segundos--;
		barraTiempo.setValue(segundos);
		barraTiempo.setString(segundos + " s");
		if(segundos <= 0) {
			enviaRespuesta();
		}
	}

	// Envía la palabra o el número al servidor
	private void enviaRespuesta() {
		if(!btnEnviar.isEnabled()) {
			return;
		}
		temporizador.stop();
		String respuesta = txtRespuesta.getText().trim();
		if(tipoRonda.equals("LETRAS")) {
			pw.println("PALABRA " + respuesta);
		}else {
			pw.println("NUMERO " + respuesta);
		}
		activaRespuesta(false);
		barraTiempo.setString("Enviado: " + respuesta);
		lblEstado.setText("Esperando al rival...");
	}

	// Escribe el resultado de la ronda en el marcador
	private void muestraResultado(String resultado) {
		String[] jugadores = resultado.split(" ");
		if(tipoRonda.equals("LETRAS")) {
			escribe("--- Resultado de la ronda de letras ---");
		}else {
			escribe("--- Resultado de la ronda de cifras ---");
		}
		for(int i = 0; i < jugadores.length; i++) {
			String[] datos = jugadores[i].split(":", -1);
			String respuesta = datos[1];
			if(respuesta.isEmpty()) {
				respuesta = "(nada)";
			}
			escribe(String.format("  %-12s %-12s %3s puntos", datos[0], respuesta, datos[2]));
		}
	}

	// Muestra el marcador final y quién ha ganado
	private void muestraFinal(String fin) {
		String[] jugadores = fin.split(" ");
		String ganador = "";
		int maximo = -1;
		boolean empate = false;
		escribe("=== FIN DE LA PARTIDA ===");
		for(int i = 0; i < jugadores.length; i++) {
			String[] datos = jugadores[i].split(":");
			int puntos = Integer.parseInt(datos[1]);
			escribe(String.format("  %-12s %3d puntos", datos[0], puntos));
			if(puntos > maximo) {
				maximo = puntos;
				ganador = datos[0];
				empate = false;
			}else if(puntos == maximo) {
				empate = true;
			}
		}
		panelFichas.removeAll();
		panelFichas.revalidate();
		panelFichas.repaint();
		lblObjetivo.setText(" ");
		if(empate) {
			lblEstado.setText("¡Empate!");
		}else if(ganador.equals(nombre)) {
			lblEstado.setText("¡Has ganado con " + maximo + " puntos!");
		}else {
			lblEstado.setText("Ha ganado " + ganador + " con " + maximo + " puntos");
		}
	}

	// Muestra el ranking global en una ventana
	private void muestraRanking(String ranking) {
		String[] jugadores = ranking.split(" ");
		String html = "<html><h2>Ranking global</h2><table border='1' cellpadding='5'>"
				+ "<tr><th>#</th><th>Jugador</th><th>Partidas</th><th>Ganadas</th><th>Puntos</th></tr>";
		for(int i = 0; i < jugadores.length; i++) {
			String[] datos = jugadores[i].split(":");
			html = html + "<tr><td>" + (i + 1) + "</td><td>" + datos[0] + "</td><td>" + datos[1] + "</td><td>" + datos[2] + "</td><td>" + datos[3] + "</td></tr>";
		}
		html = html + "</table><p>También en http://localhost:8080</p></html>";
		JOptionPane.showMessageDialog(this, html, "Ranking", JOptionPane.INFORMATION_MESSAGE);
	}

	// Crea una ficha amarilla con una letra o un número
	private JLabel creaFicha(String texto) {
		JLabel ficha = new JLabel(texto, SwingConstants.CENTER);
		ficha.setOpaque(true);
		ficha.setBackground(AMARILLO);
		ficha.setForeground(AZUL);
		ficha.setFont(new Font("Arial", Font.BOLD, 30));
		ficha.setPreferredSize(new Dimension(65, 65));
		ficha.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
		return ficha;
	}

	// Crea una etiqueta centrada con el tamaño y el color dados
	private JLabel creaEtiqueta(String texto, int tamano, Color color) {
		JLabel etiqueta = new JLabel(texto, SwingConstants.CENTER);
		etiqueta.setFont(new Font("Arial", Font.BOLD, tamano));
		etiqueta.setForeground(color);
		return etiqueta;
	}

	// Activa o desactiva la caja de texto y el botón
	private void activaRespuesta(boolean activo) {
		txtRespuesta.setEnabled(activo);
		btnEnviar.setEnabled(activo);
	}

	// Añade una línea al marcador
	private void escribe(String texto) {
		areaMarcador.append(texto + "\n");
		areaMarcador.setCaretPosition(areaMarcador.getDocument().getLength());
	}

	// Cierra la conexión y la aplicación
	private void cierra() {
		try {
			if(s != null) {
				s.close();
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		System.exit(0);
	}

	// Pide el nombre, abre la ventana y se conecta
	public static void main(String[] args) {
		String nombre = JOptionPane.showInputDialog(null, "Dame tu nombre", "Cifras y Letras", JOptionPane.QUESTION_MESSAGE);
		if(nombre == null || nombre.trim().isEmpty()) {
			System.exit(0);
		}
		ClienteGUI ventana = new ClienteGUI(nombre.trim());
		ventana.setVisible(true);
		ventana.conecta("localhost", 6666);
	}
}