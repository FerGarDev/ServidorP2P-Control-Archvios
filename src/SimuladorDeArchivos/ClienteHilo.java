package SimuladorDeArchivos;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;

//Esta clase servirá para que cada cliente creado sea un hilo que pueda actuar de forma paralela
public class ClienteHilo extends Thread {
	// Definimos los atrobutos
	private Socket socket;
	private BufferedReader entrada;
	private BufferedWriter salida;
	private Servidor server;

	// Creamos el constructor
	public ClienteHilo(Socket socket, Servidor server) {
		this.socket = socket;
		this.server = server;

	}

	// Creamos su método run en el que creamos los diferentes métodos para leer
	// mensajes de otro cliente, enviarlos y llamar al método que procesa la
	// solicitud recibida en el menú interactivo del cliente
	public void run() {
		try {
			entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
			salida = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
			String linea;

			while ((linea = entrada.readLine()) != null) {
				procesarSolicitud(linea);
			}
		} catch (Exception e) {

		}
	}

	// Creamos el método que envía al servidor la instrucción a realizar. Recibimos
	// por parámetros los datos del cliente a registrar
	public void register(String nombre, String ip, int puerto, ArrayList<String> listaArchivos) {
		// Creamos el objeto cliente
		ClienteInfo cliente = new ClienteInfo(ip, puerto, listaArchivos);
		// Lo añadimos al hashmap
		server.añadirCliente(nombre, cliente);
		try {
			// Enviamos el mensaje al servidor con el comando para que realice la opción
			// correspondiente en el switch
			salida.write("REGISTER <" + nombre + "> <" + puerto + "> <" + listaArchivos + ">\n");
			salida.flush();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	// Creamos el método que permite borrar a un usuario de la sesión. Para ello
	// enviaremos el comando al servidor, el cual realizará la acción
	// correspondiente del switch
	public void unregister(String nombre) {
		server.quitarCliente(nombre);
		try {
			salida.write("UNREGISTER <" + nombre + ">\n");
			salida.flush();
			salida.close();
			entrada.close();
			socket.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	// Este método indica por medio de comando que el cliente quiere listar a los
	// usuarios conectados en ese momento
	public void listar(String nombre) {
		try {
			salida.write("LIST " + server.listarClientes(nombre) + "\n");
			salida.flush();
		} catch (IOException e) {
			e.printStackTrace();

		}
	}

	// Método que conecta con el servidor para que verifique si un usuario que tiene
	// el archivo buscado está en la lista de registros. SI el usuario no se ha
	// registrado todavía no podrá hacerlo
	public void buscar(String nombre, String archivo) {
		try {
			if (server.esta(nombre)) {
				if (server.comprobar(nombre, archivo)) {
					salida.write("FOUND <" + archivo + "> " + server.listarClientesConDatos() + "\n");
					salida.flush();
				} else {
					salida.write("NOT_FOUND <" + archivo + ">\n");
					salida.flush();
				}
			} else {
				salida.write("Debes estar registrado para buscar\n");
				salida.flush();
			}

		} catch (IOException e) {
			e.printStackTrace();

		}
	}

	// Se pasa la informacion para informar al loogger
	public void logger(String nombre, String archivo, String nombreDescarga) {
		server.avisarDescarga(nombre, archivo, nombreDescarga);
	}

	// Este método entra en un switch con diferentes acciones dependiendo de lo que
	// quiera hacer el cliente desde el menú
	public void procesarSolicitud(String linea) {
		String[] sentencia = linea.split(" ");
		String comando = sentencia[0];
		switch (comando) {
		case "REGISTER":
			ArrayList<String> listaArchivos = new ArrayList<>();
			for (int i = 4; i < sentencia.length; i++) {
				listaArchivos.add(sentencia[i]);
			}
			register(sentencia[1], sentencia[2], Integer.parseInt(sentencia[3]), listaArchivos);
			break;
		case "LIST":
			listar(sentencia[1]);
			break;
		case "SEARCH":
			buscar(sentencia[1], sentencia[2]);
			break;
		case "UNREGISTER":
			unregister(sentencia[1]);
			break;
		case "LOGGER":
			logger(sentencia[1], sentencia[2], sentencia[3]);
			break;
		default:
			System.out.println("Esa opcion no existe");
			break;
		}
	}
}
