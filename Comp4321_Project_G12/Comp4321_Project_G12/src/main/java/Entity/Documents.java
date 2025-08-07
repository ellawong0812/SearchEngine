package Entity;

import java.io.Serial;
import java.io.Serializable;

public class Documents implements Serializable {
    @Serial
    private static final long serialVersionUID = 2L;
    public Integer documentId;
    public Integer length;
    public Long lastModified;
    public String title;
    public Documents(Integer documentId, Integer length, Long lastModified, String title) {
        this.documentId = documentId;
        this.length = length;
        this.lastModified = lastModified;
        this.title = title;
    }

    @Override
    public boolean equals(Object obj) {
        if(obj instanceof Documents) {
            Documents doc = (Documents) obj;
            return documentId.equals(doc.documentId);
        }
        return false;
    }
}
