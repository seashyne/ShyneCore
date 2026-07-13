package seashyne.shynecore.client.avatar;

public final class AvatarPartState {
    private boolean visible = true;
    private float posX;
    private float posY;
    private float posZ;
    private float rotX;
    private float rotY;
    private float rotZ;
    private float scaleX = 1f;
    private float scaleY = 1f;
    private float scaleZ = 1f;

    public boolean visible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }
    public float posX() { return posX; }
    public float posY() { return posY; }
    public float posZ() { return posZ; }
    public void setPosition(float x, float y, float z) { this.posX = x; this.posY = y; this.posZ = z; }
    public float rotX() { return rotX; }
    public float rotY() { return rotY; }
    public float rotZ() { return rotZ; }
    public void setRotation(float x, float y, float z) { this.rotX = x; this.rotY = y; this.rotZ = z; }
    public float scaleX() { return scaleX; }
    public float scaleY() { return scaleY; }
    public float scaleZ() { return scaleZ; }
    public void setScale(float x, float y, float z) { this.scaleX = x; this.scaleY = y; this.scaleZ = z; }

    public AvatarPartState copy() {
        AvatarPartState copy = new AvatarPartState();
        copy.visible = this.visible;
        copy.posX = this.posX;
        copy.posY = this.posY;
        copy.posZ = this.posZ;
        copy.rotX = this.rotX;
        copy.rotY = this.rotY;
        copy.rotZ = this.rotZ;
        copy.scaleX = this.scaleX;
        copy.scaleY = this.scaleY;
        copy.scaleZ = this.scaleZ;
        return copy;
    }
}
