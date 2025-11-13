package SimuladorDeArchivos;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.InputMismatchException;
import java.util.Scanner;
import java.util.Set;
import java.util.logging.Logger;

import SimuladorDeArchivos.Servidor;

public class Servidor {

	// Definimos los atributos de la clase servidor
	private Socket socketCliente;
	private ServerSocket socketServidor;
	private BufferedReader entrada;
	private PrintWriter salida;
	private HashMap<String, ClienteInfo> infoClientes;
	private HashMap<String, ClienteInfo> clientesConDatosTemp;
	public static final Logger logger = Logger.getLogger(Servidor.class.getName());

	// Contructor que esperar a la conexion del cliente, cuando la acepte se le
	// daran los valores correspondientes
	public Servidor(int puerto) {
		this.socketCliente = null;
		this.socketServidor = null;
		this.infoClientes = new HashMap<String, ClienteInfo>();
		this.clientesConDatosTemp = new HashMap<String, ClienteInfo>();
		try {
			socketServidor = new ServerSocket(puerto);
			System.out.println("Esperando conexión...");
			// El servidor estará esperando conexiones de clientes constantemente
			while (true) {
				socketCliente = socketServidor.accept();
				System.out.println("Conexión acceptada: " + socketCliente);
				ClienteHilo cliente = new ClienteHilo(socketCliente, this);
				cliente.start();
			}
		} catch (IOException e) {
			System.out.println("No puede escuchar en el puerto: " + puerto);
			System.exit(-1);
		}
	}

	// Creamos el método para registrar un cliente añadiéndolo al hashmap
	public synchronized void añadirCliente(String nombre, ClienteInfo cliente) {
		infoClientes.put(nombre, cliente);
		logger.info("El usuario " + nombre + " se registro\n");
	}

	// Creamos el método para eliminar un cliente quitándolo del hashmap
	public synchronized void quitarCliente(String nombre) {
		infoClientes.remove(nombre);
		logger.info("El usuario " + nombre + " se desconecto\n");
	}

	// Método para listar los clientes registrados en ese momento
	public synchronized String listarClientes(String nombre) {
		if (infoClientes.isEmpty()) {
			return "No hay usuarios registrados";
		} else {
			// Usaremos un stringbuilder para imprimir de manera sencilla la lista de claves
			// del hashmap
			StringBuilder linea = new StringBuilder();
			ArrayList<String> keys = new ArrayList<>(infoClientes.keySet());
			for (int i = 0; i < keys.size(); i++) {
				if (i == keys.size() - 1) {
					linea.append("<" + keys.get(i) + ">");
				} else {
					linea.append("<" + keys.get(i) + "> ");
				}
			}
			String clientes = linea.toString();
			logger.info("El usuario " + nombre + " listo clientes conectados\n");
			return clientes;
		}
	}

	// Este método hará lo mismo que el anterior pero para la lista de clientes con
	// el archivo buscado
	public String listarClientesConDatos() {
		StringBuilder linea = new StringBuilder();
		ArrayList<String> keys = new ArrayList<>(clientesConDatosTemp.keySet());
		for (int i = 0; i < keys.size(); i++) {
			if (i == keys.size() - 1) {
				linea.append("<" + keys.get(i) + ">:<" + clientesConDatosTemp.get(keys.get(i)).getIp() + ">:<"
						+ clientesConDatosTemp.get(keys.get(i)).getPuerto() + ">");
			} else {
				linea.append("<" + keys.get(i) + ">:<" + clientesConDatosTemp.get(keys.get(i)).getIp() + ">:<"
						+ clientesConDatosTemp.get(keys.get(i)).getPuerto() + ">, ");
			}
		}
		clientesConDatosTemp.clear();
		String clientes = linea.toString();
		return clientes;
	}

	// Este método servirá para verificar si un cliente conectado tiene el archivo
	// buscado. Si lo tiene lo añadirá a la lista de clientes con datos temporal y
	// devolverá true. Se evitará incluir en la lista al cliente que hace la
	// búsqueda del archivo
	public synchronized boolean comprobar(String nombre, String archivo) {
		boolean existe = false;
		ArrayList<String> keys = new ArrayList<>(infoClientes.keySet());
		for (int i = 0; i < infoClientes.size(); i++) {
			String nombreTemp = keys.get(i);
			for (int j = 0; j < infoClientes.get(nombreTemp).getListaArchivos().size(); j++) {
				if (infoClientes.get(nombreTemp).getListaArchivos().get(j).equals(archivo)
						&& !nombreTemp.equals(nombre)) {
					clientesConDatosTemp.put(nombreTemp, infoClientes.get(nombreTemp));
					existe = true;
				}
			}
		}
		logger.info("El usuario " + nombre + " busco un archivo llamado " + archivo + "\n");
		return existe;
	}

	// Método que avisa con el logger que x cliente intentó descargar algo
	public void avisarDescarga(String nombre, String archivo, String nombreDescarga) {
		logger.info("El usuario " + nombre + " intento descargo el archvo " + archivo + " de " + nombreDescarga + "\n");
	}

	// Método para saber si infoClientes contiene una clave pasada por parámetro
	public boolean esta(String nombre) {
		return infoClientes.containsKey(nombre);
	}

	// Método main que instancia el objeto servidor
	public static void main(String[] args) {
		Servidor servidor = new Servidor(5568);
	}

}
