import util.GameObject;
import util.Point3f;

// Student Number: 21320086

public class Player extends GameObject {

    private float degreeAngle = 00.00f;
    private float degreeTurn = 2.0f;

    public Player(String textureLocation, int width, int height, Point3f centre) {
        super(textureLocation, width, height, centre);
    }

    public void turnLeft() {
        degreeAngle -= degreeTurn;
        wrapAngle();
    }

    public void turnRight() {
        degreeAngle += degreeTurn;
        wrapAngle();
    }

    private void wrapAngle() {
        if (degreeAngle >= 360f) degreeAngle -= 360f;
        if (degreeAngle < 0f) degreeAngle += 360f;
    }

    public float getDegreeAngle() {
        return degreeAngle;
    }

    public void setDegreeAngle(float degreeAngle) {
        this.degreeAngle = degreeAngle;
        wrapAngle();
    }

    public float getDegreeTurn() {
        return degreeTurn;
    }

    public void setDegreeTurn(float degreeTurn) {
        this.degreeTurn = degreeTurn;
    }
}
