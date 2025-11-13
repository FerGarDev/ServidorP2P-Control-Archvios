package SimuladorDeArchivos;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.util.HashMap;

// Creamos esta clase que se iniciará cada vez que se cree un cliente para escuchar por UDP todo el rato, de esta forma puede recibir solicitudes de descarga
public class hiloEscucharUDP extends Thread {
	private DatagramSocket socket;

	// Le pasamos por parámetro el Socket de UDP
	public hiloEscucharUDP(DatagramSocket socket) {
		this.socket = socket;

	}

	@Override
	public void run() {
		try {
			byte[] mensajeRecibido = new byte[1024];
			System.out.println("Escuchando peticiones UDP en el puerto " + socket.getLocalPort());

			// Ejecutamos este bucle para que esté haciendo escucha activa constantemente
			// por si llega una petición de descarga
			while (!socket.isClosed()) {
				DatagramPacket paqueteUDP = new DatagramPacket(mensajeRecibido, mensajeRecibido.length);
				socket.receive(paqueteUDP); // Recibimos un paquete por UDP

				// Pasamos el paquete recibido por UDP a un String puesto que es recibido en
				// bytes
				String mensaje = new String(paqueteUDP.getData(), 0, paqueteUDP.getLength()).trim();

				System.out.println("\nMensaje UDP recibido: " + mensaje);

				// Si el mensaje empieza con GET lo spliteamos, cogemos el archivo que quiere el
				// cliente y lo enviamos en un mensaje con DATA + Nombre del archivo
				if (mensaje.startsWith("GET")) {
					String[] partes = mensaje.split(" ");
					if (!(partes.length <= 1)) {
						String archivo = partes[1];

						String respuesta = "DATA " + archivo + " <Texto_simulado>";
						byte[] datosRespuesta = respuesta.getBytes("UTF-8");

						// Creamos un paquete UDP y usamos los datos del paquete entrante, usando su ip
						// y su puerto
						DatagramPacket respuestaPaquete = new DatagramPacket(datosRespuesta, datosRespuesta.length,
								paqueteUDP.getAddress(), paqueteUDP.getPort());
						socket.send(respuestaPaquete);
						System.out.println("Archivo " + archivo + " enviado a " + paqueteUDP.getAddress() + ":"
								+ paqueteUDP.getPort());
					}
					// Si el mensaje comienza con ACK confirmaremos que el otro cliente ha
					// descargado el archivo correctamente
				} else if (mensaje.equals("ACK")) {
					System.out.println("El cliente confirma que ha descargado el archivo correctamente desde la ip "
							+ paqueteUDP.getAddress() + " por el puerto " + paqueteUDP.getPort());
					System.out.println("\n=== MENU CLIENTE ===");
					System.out.println("1. REGISTER");
					System.out.println("2. LIST");
					System.out.println("3. SEARCH");
					System.out.println("4. UNREGISTER");
					System.out.print("Opcion: ");
				}
			}

		} catch (SocketException e) {
	        if (socket.isClosed()) {
	            System.out.println("Socket cerrado, hilo UDP detenido");
	        } else {
	            e.printStackTrace(); 
	        }
	    }
		
		catch (IOException e) {
			e.printStackTrace();
		}
	}

}
