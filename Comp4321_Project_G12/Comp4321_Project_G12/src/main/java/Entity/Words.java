package Entity;

import java.io.Serial;
import java.io.Serializable;

public class Words implements Serializable {
    @Serial
    private static final long serialVersionUID = 5L;
    public Integer wordId;
    public Words(Integer wordId) {
        this.wordId = wordId;
    }
}
