package Entity;

public class Hitword{
    private String word;
    private int hit;
    public Hitword(String word, int hit) {
        this.word = word;
        this.hit = hit;
    }
    public String getWord() {
        return word;
    }
    public void setWord(String word) {
        this.word = word;
    }
    public int getHit() {
        return hit;
    }
    public void setHit(int hit) {
        this.hit = hit;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }

        Hitword other = (Hitword) obj;

        return this.word.equals(other.word);
    }
}
