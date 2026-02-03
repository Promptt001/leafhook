package dev.leafhook.leafhook;

/**
 * A named trigger token you can select/edit from the Meteor ClickGUI.
 */
public class Payload {
    public String name;
    public String token;

    // Gson needs a no-args ctor.
    public Payload() {}

    public Payload(String name, String token) {
        this.name = name;
        this.token = token;
    }
}
