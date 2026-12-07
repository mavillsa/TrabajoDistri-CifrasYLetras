package servidor;

public class Solucion {
	private int valor;
	private String expresion;

	public Solucion(int valor, String expresion) {
		this.valor = valor;
		this.expresion = expresion;
	}
	public int getValor() {
		return valor;
	}
	public String getExpresion() {
		return expresion;
	}
}