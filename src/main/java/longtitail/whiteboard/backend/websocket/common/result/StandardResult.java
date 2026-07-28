package longtitail.whiteboard.backend.websocket.common.result;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StandardResult<T> {
	/**
	 * HTTP响应码
	 */
	private int code;

	/**
	 * 错误信息
	 */
	private String msg;

	/**
	 * 响应数据
	 */
	private T data;
}
