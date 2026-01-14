package com.example.mdm;

import org.apache.guacamole.GuacamoleException;
import org.apache.guacamole.net.GuacamoleSocket;
import org.apache.guacamole.net.GuacamoleTunnel;
import org.apache.guacamole.net.InetGuacamoleSocket;
import org.apache.guacamole.net.SimpleGuacamoleTunnel;
import org.apache.guacamole.protocol.ConfiguredGuacamoleSocket;
import org.apache.guacamole.protocol.GuacamoleConfiguration;
import org.apache.guacamole.servlet.GuacamoleHTTPTunnelServlet;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
public class GuacamoleTunnelController extends GuacamoleHTTPTunnelServlet {

    @Autowired
    private SshRegistryService sshRegistryService;

    @Value("${guacd.host}")
    private String guacdHost;

    @Value("${guacd.port}")
    private int guacdPort;

    @Override
    @RequestMapping(path = "tunnel")
    protected GuacamoleTunnel doConnect(HttpServletRequest request) throws GuacamoleException {
        String deviceId = request.getParameter("deviceId");
        if (deviceId == null) {
            throw new GuacamoleException("Missing deviceId parameter");
        }

        Map<Object, Object> sessionInfo = sshRegistryService.getSessionInfo(deviceId);
        if (sessionInfo.isEmpty()) {
            throw new GuacamoleException("No session found for deviceId: " + deviceId);
        }

        String port = (String) sessionInfo.get("port");
        String vncPassword = (String) sessionInfo.get("vncPassword");

        // 1. Create configuration (e.g., VNC connection)
        GuacamoleConfiguration config = new GuacamoleConfiguration();
        config.setProtocol("vnc");
        config.setParameter("hostname", "localhost");
        config.setParameter("port", port);
        config.setParameter("password", vncPassword);

        // 2. Connect to guacd
        GuacamoleSocket socket = new ConfiguredGuacamoleSocket(
            new InetGuacamoleSocket(guacdHost, guacdPort),
            config
        );

        // 3. Return the tunnel
        return new SimpleGuacamoleTunnel(socket);
    }
}
