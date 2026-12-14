package GlowLab.Backend.observer;

/**
 * Patrón Observer: cualquier clase que quiera "enterarse" de una compra confirmada
 * implementa esta interfaz. GlowLabService (el sujeto) los notifica a todos.
 */
public interface CompraObserver {

    void onCompraConfirmada(CompraEvento evento);

    /** Nombre descriptivo para los logs. */
    default String nombre() {
        return getClass().getSimpleName();
    }
}
