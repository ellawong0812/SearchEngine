package Entity;

import java.io.Serial;
import java.io.Serializable;
import java.util.Vector;

public class Posting implements Serializable
{
    @Serial
    private static final long serialVersionUID = 4L;
    public Integer doc;
    public Integer freq;
    //a word can occur multiple times
    public Vector<Integer> wordLocation;
    public Posting(Integer doc, Integer freq, Vector<Integer> wordLocation)
    {
        this.doc = doc;
        this.freq = freq;
        this.wordLocation = wordLocation;
    }

    public boolean equals(Integer id) {
        return doc.equals(id);
    }

    @Override
    public boolean equals(Object obj) {
        if(obj instanceof Posting){
            Posting p = (Posting)obj;
            return doc.equals(p.doc);
        }
        return false;
    }
}
