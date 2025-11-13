package SimuladorDeArchivos;

import java.util.ArrayList;

//Creamos esta clase que nos servirá para almacenar objetos clientes en el hashmap de server
public class ClienteInfo {
	// Definimos atributos
	private String ip;
	private int puerto;
	private ArrayList<String> listaArchivos;

	// Creamos el constructor
	public ClienteInfo(String ip, int puerto, ArrayList<String> listaArchivos) {
		this.ip = ip;
		this.puerto = puerto;
		this.listaArchivos = listaArchivos;
	}

	// Definimos getters y setters
	public String getIp() {
		return ip;
	}

	public void setIp(String ip) {
		this.ip = ip;
	}

	public int getPuerto() {
		return puerto;
	}

	public void setPuerto(int puerto) {
		this.puerto = puerto;
	}

	public ArrayList<String> getListaArchivos() {
		return listaArchivos;
	}

	public void setListaArchivos(ArrayList<String> listaArchivos) {
		this.listaArchivos = listaArchivos;
	}

}
