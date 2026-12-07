package backend;

// ABSTRACCIÓN: clase abstracta, no se puede instanciar con new.
// Es la plantilla base para Jugador, Enemigo, etc.
// INTERFAZ: Serializable permite guardar el objeto en archivo.
public abstract class EntidadJuego implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    // ENCAPSULAMIENTO: atributos privados, se acceden solo por getters/setters.
    private String nombre;
    private int hp, maxHp, atk, def;
    private String sprite;

    // SOBRECARGA DE CONSTRUCTORES: este llama al completo con valores por defecto.
    public EntidadJuego(String nombre) { this(nombre, 100, 10, 5, "desconocido.png"); }

    // Constructor completo (las subclases lo usan con super).
    public EntidadJuego(String nombre, int hp, int atk, int def, String sprite) {
        setNombre(nombre); this.maxHp = Math.max(1, hp); this.hp = this.maxHp;
        setAtk(atk); setDef(def); this.sprite = sprite;
    }

    // Daño que resta la defensa (mínimo 1). Las subclases pueden sobrescribirlo (POLIMORFISMO).
    public int recibirDanio(int potencia) {
        return potencia <= 0 ? 0 : recibirDanioDirecto(Math.max(1, potencia - def));
    }

    // Daño que ignora la defensa. Devuelve la vida realmente perdida.
    public int recibirDanioDirecto(int cantidad) {
        int antes = hp;
        hp -= Math.min(hp, Math.max(0, cantidad));
        return antes - hp;
    }

    // POLIMORFISMO: el objetivo puede ser cualquier subclase de EntidadJuego.
    public int atacar(EntidadJuego objetivo) {
        if (!estaVivo() || objetivo == null || !objetivo.estaVivo()) return 0;
        return objetivo.recibirDanio(atk);
    }

    public boolean estaVivo() { return hp > 0; }

    // Valor calculado a partir de hp y maxHp.
    public double getPorcentajeHp() { return 100.0 * hp / maxHp; }

    // GETTERS Y SETTERS (ENCAPSULAMIENTO): los setters validan los valores.
    public String getNombre() { return nombre; }
    public void setNombre(String n) { nombre = n == null || n.trim().isEmpty() ? "Entidad" : n.trim(); }
    public int getHp() { return hp; }
    public void setHp(int valor) { hp = Math.max(0, Math.min(maxHp, valor)); }
    public int getMaxHp() { return maxHp; }
    public void setMaxHp(int valor) { maxHp = Math.max(1, valor); hp = Math.min(hp, maxHp); }
    public int getAtk() { return atk; }
    public void setAtk(int valor) { atk = Math.max(0, valor); }
    public int getDef() { return def; }
    public void setDef(int valor) { def = Math.max(0, valor); }
    public String getSprite() { return sprite; }
    public void setSprite(String valor) { sprite = valor; }
}
