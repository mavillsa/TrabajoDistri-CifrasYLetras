package servidor;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

public class BuscaSolucion implements Callable<Solucion> {
	private int[] cifras;
	private int i;
	private int j;
	private int objetivo;
	private int mejorValor;
	private String mejorExpresion;

	public BuscaSolucion(int[] cifras, int i, int j, int objetivo) {
		this.cifras = cifras;
		this.i = i;
		this.j = j;
		this.objetivo = objetivo;
	}
	// Busca la mejor cuenta que empieza por la pareja de números (i, j)
	public Solucion call() {
		List<Integer> nums = new ArrayList<>();
		List<String> exprs = new ArrayList<>();
		for(int k = 0; k < 6; k++) {
			nums.add(cifras[k]);
			
			exprs.add(String.valueOf(cifras[k]));
		}
		mejorValor = cifras[i];
		mejorExpresion = String.valueOf(cifras[i]);
		combina(nums, exprs, i, j);
		return new Solucion(mejorValor, mejorExpresion);
	}
	// Actualiza la mejor solución y sigue probando todas las parejas que quedan
	private void busca(List<Integer> nums, List<String> exprs) {
		for(int k = 0; k < nums.size(); k++) {
			if(Math.abs(objetivo - nums.get(k)) < Math.abs(objetivo - mejorValor)) {
				mejorValor = nums.get(k);
				mejorExpresion = exprs.get(k);
			}
		}
		if(mejorValor == objetivo) {
			return;
		}
		for(int p = 0; p < nums.size(); p++) {
			for(int q = p + 1; q < nums.size(); q++) {
				combina(nums, exprs, p, q);
			}
		}
	}
	// Prueba + - x / con dos números y sigue buscando con el resultado
	private void combina(List<Integer> nums, List<String> exprs, int p, int q) {
		int a = nums.get(p);
		int b = nums.get(q);
		String ea = exprs.get(p);
		String eb = exprs.get(q);
		List<Integer> resultados = new ArrayList<>();
		List<String> textos = new ArrayList<>();

		resultados.add(a + b);
		textos.add("(" + ea + " + " + eb + ")");
		resultados.add(a * b);
		textos.add("(" + ea + " x " + eb + ")");
		if(a > b) {
			resultados.add(a - b);
			textos.add("(" + ea + " - " + eb + ")");
		}
		if(b > a) {
			resultados.add(b - a);
			textos.add("(" + eb + " - " + ea + ")");
		}
		if(a % b == 0) {
			resultados.add(a / b);
			textos.add("(" + ea + " / " + eb + ")");
		}
		if(a != b && b % a == 0) {
			resultados.add(b / a);
			textos.add("(" + eb + " / " + ea + ")");
		}

		for(int r = 0; r < resultados.size(); r++) {
			List<Integer> nuevosNums = new ArrayList<>();
			List<String> nuevasExprs = new ArrayList<>();
			for(int k = 0; k < nums.size(); k++) {
				if(k != p && k != q) {
					nuevosNums.add(nums.get(k));
					nuevasExprs.add(exprs.get(k));
				}
			}
			nuevosNums.add(resultados.get(r));
			nuevasExprs.add(textos.get(r));
			busca(nuevosNums, nuevasExprs);
		}
	}
}