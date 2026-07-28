package longtitail.whiteboard.backend.websocket.data;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Member {
	private Integer userId;

	private String username;

	private Boolean isAdmin;
}
