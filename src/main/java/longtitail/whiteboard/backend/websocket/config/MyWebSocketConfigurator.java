package longtitail.whiteboard.backend.websocket.config;


import jakarta.websocket.HandshakeResponse;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpointConfig;

public class MyWebSocketConfigurator extends ServerEndpointConfig.Configurator {
	@Override
	public void modifyHandshake(ServerEndpointConfig sec,
	                            HandshakeRequest request,
	                            HandshakeResponse response) {
		super.modifyHandshake(sec,
		                      request,
		                      response);
	}
}
