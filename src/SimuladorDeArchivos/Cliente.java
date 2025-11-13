package SimuladorDeArchivos;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.Socket;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.InputMismatchException;
import java.util.Scanner;

class ExcepcionPropia extends Exception {
	public ExcepcionPropia() { // Constructor por defecto
		super();
	}
}

//Definimos los atrobutos de la clase
public class Cliente {
	private Socket socket;
	private String nombre;
	private String ip;
	private int puerto;
	private BufferedReader entrada;
	private BufferedWriter salida;
	private boolean registrado;
	private boolean descargar;
	// Es importante definir en atributos el Socket de UDP y el puerto
	private DatagramSocket socketUDP;
	private int puertoUDP;

	// Pasamos por parámetros ip y puerto y los usamos para iniciar el socket
	public Cliente(String ip, int puerto) {
		try {
			socket = new Socket(ip, puerto);
			this.ip = ip;
			this.puerto = puerto;
			this.descargar = false;
			System.out.println("Conectado al servidor con la ip: " + ip + " a través del puerto: " + puerto);
			entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
			salida = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
			this.registrado = false;
			// Inicializamos el socket UDP y el puertoUDP, con getLocalPort conseguimos que
			// nos asigne un puerto distinto a cada cliente creado
			socketUDP = new DatagramSocket();
			puertoUDP = socketUDP.getLocalPort();
			System.out.println("Puerto UDP del cliente: " + puertoUDP);
			// Iniciamos un hilo que escuchará constantemente por UDP
			escucharUDP();
			// Mostramos menú al usuario
			mostrarMenu();

		} catch (IOException e) {
			System.out.println("No se ha podido establecer la conexión " + e.getMessage());
		}
	}

	// Creamos una excepción propia
	private static void metodoExcepcion() throws ExcepcionPropia {
		ExcepcionPropia ee = new ExcepcionPropia();
		throw ee;
	}

	// Método para cerrar recursos
	public void cerrar() {
		try {
			salida.close();
			entrada.close();
			socket.close();
			socketUDP.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
		System.out.println("\nHasta la proxima");
	}

	// Mostramos menú interactivo para el usuario, dependiendo de lo que elija
	// llamaremos a un método u otro
	private void mostrarMenu() {
		Scanner sc = new Scanner(System.in);
		boolean continuar = true;

		while (continuar) {
			System.out.println("\n=== MENU CLIENTE ===");
			System.out.println("1. REGISTER");
			System.out.println("2. LIST");
			System.out.println("3. SEARCH");
			System.out.println("4. UNREGISTER");
			System.out.print("Opcion: ");
			try {
				int opcion = sc.nextInt();
				switch (opcion) {
				case 1:
					register();
					break;
				case 2:
					list();
					break;
				case 3:
					search();
					break;
				case 4:
					unregister();
					continuar = false;
					break;
				default:
					System.err.println("Introduce un numero correcto");
				}

			} catch (InputMismatchException e) {
				System.err.println("Introuce un dato numerico");
				sc.nextLine();
			}
		}
		// Cerramos recursos al terminar
		cerrar();

	}

	// Método para mandar el comando registrar con la sintaxis establecida
	public void register() {
		Scanner sc = new Scanner(System.in);
		if (registrado) {
			System.out.println("Ya estas registrado");
		} else {
			// Si algún caracter del String es un espacio (Ascii 32) lanzaremos una nueva
			// excepción propia
			try {
				System.out.print("Introduce tu nombre (sin espacios, maximo 10 caracteres): ");
				nombre = sc.nextLine();
				// Si el nombre es una espacio o contiene espacios lanza excepción
				if (nombre.equals("")) {
					metodoExcepcion();
				}
				for (int i = 0; i < nombre.length(); i++) {
					if (nombre.charAt(i) == 32 || nombre.length() >= 10) {
						metodoExcepcion();
					}
				}
				System.out.print("Introduce tus archivos (separados por espacios): ");
				String archivos = sc.nextLine();

				// Enviamos los datos de registro en texto plano siguiendo la sintaxis indicada
				String linea = "REGISTER " + nombre + " " + ip + " " + puertoUDP + " " + archivos + "\n";

				// Escribimos los datos y los escribimos con el atributo salida (bufferedWriter)
				salida.write(linea);
				// Forzamos la escritura inmediata
				salida.flush();
				// Cambiamos registrado a true
				registrado = true;
				// Leemos qué dice el servidor
				leerRespuestaServidor();
			} catch (IOException e) {
				System.out.println("Error " + e.getMessage());
			} catch (ExcepcionPropia e) {
				System.err.println(
						"El nombre no puede contener espacios o tantos caracteres o no debe de ser dejado vacio");
			}
		}

	}

	// Método para cerrar sesión
	public void unregister() {
		if (nombre == null) {
			nombre = "sin_nombre_registrado";
		}
		// Enviamos el comando de cierre de sesión al servidor y leemos su respuesta
		String linea = "UNREGISTER " + nombre + "\n";
		try {
			salida.write(linea);
			salida.flush();
			leerRespuestaServidor();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	// Método que permite ver quiénes están conectados al servidor
	public void list() {
		String linea = "LIST " + nombre + "\n";
		try {
			salida.write(linea);
			salida.flush();
			leerRespuestaServidor();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	// Creamos un método que inicializa un hilo que escucha en UDP para
	// transferencia de archivos
	public void escucharUDP() {
		hiloEscucharUDP hiloEscucha = new hiloEscucharUDP(socketUDP);
		hiloEscucha.start();
	}

	// Método que nos permite buscar un archivo, creamos el comando con el nombre y
	// lo enviamos al servidor, que lo procesa internamente y esperando su respuesta
	public void search() {
		Scanner sc = new Scanner(System.in);
		try {
			System.out.print("¿Que archivo quieres buscar?: ");
			String nombreArchivo = sc.nextLine();
			if (nombreArchivo.equals("")) {
				metodoExcepcion();
			}

			// Enviamos el comando de búsqueda al servidor
			String linea = "SEARCH " + nombre + " " + nombreArchivo + "\n";

			salida.write(linea);
			salida.flush();
			// Llamamos al método que lee la respuesta del server
			leerRespuestaServidor();
		} catch (ExcepcionPropia e) {
			System.err.println("No debe de dejar el espacio vacio");
		} catch (Exception e) {
			System.out.println("Error al buscar el archivo " + e.getMessage());
		}
	}

	// Creamos el método descargar que recibirá por parámetro los datos del cliente
	// que tiene el archivo
	public void descarga(String ipDestino, int puertoDestino, String nombreArchivo) {
		try {
			// Enviamos solicitud para recibir con GET el archivo deseado
			InetAddress direccionIp = InetAddress.getByName(ipDestino);
			byte[] mensaje = ("GET " + nombreArchivo).getBytes("UTF-8");
			DatagramPacket paquete = new DatagramPacket(mensaje, mensaje.length, direccionIp, puertoDestino);
			DatagramSocket socketDescarga = new DatagramSocket();
			socketDescarga.send(paquete);

			// Recibimos la respuesta del cliente que tiene el archivo
			byte[] mensajeRespuestaUDP = new byte[1024];
			DatagramPacket paqueteRecibido = new DatagramPacket(mensajeRespuestaUDP, mensajeRespuestaUDP.length);
			socketDescarga.receive(paqueteRecibido);
			String mensajeRecibido = new String(paqueteRecibido.getData(), 0, paqueteRecibido.getLength(), "UTF-8");

			// Si la respuesta del cliente empieza con DATA significa que nos ha pasado el
			// archivo
			if (mensajeRecibido.startsWith("DATA")) {
				System.out.println("Se ha recibido el archivo: " + mensajeRecibido);
				String comprobacionAck = "ACK";
				byte[] mensajeBytes = comprobacionAck.getBytes("UTF-8");
				DatagramPacket paqueteAck = new DatagramPacket(mensajeBytes, mensajeBytes.length,
						paqueteRecibido.getAddress(), paqueteRecibido.getPort());
				socketDescarga.send(paqueteAck);
				System.out.println("Se ha enviado un ACK a la ip " + paqueteRecibido.getAddress() + " en el puerto "
						+ paqueteRecibido.getPort());
			} else {
				System.err.println("Error, el mensaje no comienza con DATA: " + mensajeRecibido);
			}
			// Cerramos el socket UDP para no consumir recursos
			socketDescarga.close();

		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	// Método para leer respuesta del server, si la respuesta empieza con FOUND
	// cambiará la variable descarga a true, lo cual iniciará el método para
	// descargar el archivo
	public void leerRespuestaServidor() {
		Scanner sc = new Scanner(System.in);
		try {
			String respuesta = entrada.readLine();
			if (respuesta != null) {
				System.out.println("Servidor: " + respuesta);
				if (respuesta.startsWith("FOUND")) {
					// Se pregunta si se quiere descargar normalo fragmentado
					System.out.print("¿Quieres descargar el archivo? Escribe 'Yes': ");
					String confirmar = sc.nextLine();
					if (confirmar.equals("")) {
						metodoExcepcion();
					}
					if (confirmar.equalsIgnoreCase("Yes")) {
						// Del mensaje recibido sólo necesitaremos el nombre del archivo y la
						// ip y puerto,los
						// cuales están en las posiciones 1 y como son varios se calculara dond
						String[] partesComando = respuesta.split(" ");
						if (partesComando.length > 3) {
							System.out.print("De que usuario quieres descargar el archivo: ");
							String seleccionadoNombre = sc.nextLine();
							if (seleccionadoNombre.equals("")) {
								metodoExcepcion();
							}
							int seleccionado = 0;
							boolean seguir = false;
							// Revisamos si el nombre del usuario que quieres descargar esta entre los
							// presentes y en caso de que si la variable seleccionado sera la posicion
							// correcta
							for (int i = 0; i < partesComando.length; i++) {
								if (i != 1 && i != 0 && seleccionadoNombre.length() < partesComando[i].length()
										&& partesComando[i].substring(1, seleccionadoNombre.length() + 1)
												.equals(seleccionadoNombre)) {

									seleccionado = i;
									seguir = true;
								}

							}
							if (seguir) {
								String archivo = partesComando[1];
								// Separamos en un array nuevo la ip y el puerto y guardamos este último en una
								// variable
								String[] parametrosDescarga = partesComando[seleccionado].split(":");
								// Usamos replace para quitar los símbolos de menor y mayor y guardamos la ip en
								// una variable tipo String
								String ipDestino = parametrosDescarga[1].replace("<", "").replace(">", "");
								// Parseamos la posición 2 para poder guardar ese String como un dato tipo int y
								// quitamos símbolos
								int puertoDestino = Integer.parseInt(
										parametrosDescarga[2].replace("<", "").replace(">", "").replace(",", ""));

								// Llamamos al método para descargar el archivo encontrado pasando los
								// parámetros necesarios
								descarga(ipDestino, puertoDestino, archivo);
								// Se manda info para notificar al logger en el servidor
								String linea = "LOGGER " + nombre + " " + archivo + " " + seleccionadoNombre + "\n";
								salida.write(linea);
								salida.flush();
							} else {
								System.out.println("Ese nombre no tiene el archivo buscaso");
							}
						} else {
							String archivo = partesComando[1];
							// Separamos en un array nuevo la ip y el puerto y guardamos este último en una
							// variable
							String[] parametrosDescarga = partesComando[2].split(":");
							// Usamos replace para quitar los símbolos de menor y mayor y guardamos la ip en
							// una variable tipo String
							String nombreDescarga = parametrosDescarga[0].replace("<", "").replace(">", "");
							String ipDestino = parametrosDescarga[1].replace("<", "").replace(">", "");
							// Parseamos la posición 2 para poder guardar ese String como un dato tipo int y
							// quitamos símbolos
							int puertoDestino = Integer
									.parseInt(parametrosDescarga[2].replace("<", "").replace(">", ""));
							// Si se elige fragmentado se pone cuantos fragmentos quieres
							// Llamamos al método para descargar el archivo encontrado pasando los
							// parámetros necesarios
							descarga(ipDestino, puertoDestino, archivo);
							// Se manda info para notificar al logger en el servidor
							String linea = "LOGGER " + nombre + " " + archivo + " " + nombreDescarga + "\n";
							salida.write(linea);
							salida.flush();
						}

					}
				}
			}

		} catch (

		ExcepcionPropia e) {
			System.err.println("No debe de dejar el espacio vacio");
		} catch (Exception e) {
			System.out.println("Error " + e.getMessage());
		}
	}

	// Inicializamos el cliente al ejecutar
	public static void main(String[] args) {
		new Cliente("localhost", 5568);

	}

}