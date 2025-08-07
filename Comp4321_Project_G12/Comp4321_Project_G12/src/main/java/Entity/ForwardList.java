package Entity;

import java.io.Serial;
import java.io.Serializable;
import java.util.Vector;

public class ForwardList implements Serializable {
    @Serial
    private static final long serialVersionUID = 3L;
    public Vector<Integer> list;
    public ForwardList(Vector<Integer> list) {
        this.list = list;
    }
}
