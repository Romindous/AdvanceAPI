package eu.endercentral.crazy_advancements.advancement.serialized;

import eu.endercentral.crazy_advancements.advancement.serialized.message.SerializedMessage;

public class SerializedAdvancementDisplay {
	
	private final String icon;
	private final SerializedMessage title;
	private final SerializedMessage description;
	private final String frame;
	private final String visibility;
	private final String backgroundTexture;
	
	public SerializedAdvancementDisplay(String icon, SerializedMessage title, SerializedMessage description, String frame, String visibility, String backgroundTexture) {
		this.icon = icon;
		this.title = title;
		this.description = description;
		this.frame = frame;
		this.visibility = visibility;
		this.backgroundTexture = backgroundTexture;
	}
	
	public String getIcon() {
		return icon;
	}
	
	public SerializedMessage getTitle() {
		return title;
	}
	
	public SerializedMessage getDescription() {
		return description;
	}
	
	public String getFrame() {
		return frame;
	}
	
	public String getVisibility() {
		return visibility;
	}
	
	public String getBackgroundTexture() {
		return backgroundTexture;
	}
	
}