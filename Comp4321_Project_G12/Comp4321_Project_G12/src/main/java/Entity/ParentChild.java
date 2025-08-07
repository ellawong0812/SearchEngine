package Entity;

import java.io.Serial;
import java.io.Serializable;
import java.util.Vector;

public class ParentChild implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    public Vector<Documents> parent = new Vector<>();
    public Vector<Documents> child = new Vector<>();
}
