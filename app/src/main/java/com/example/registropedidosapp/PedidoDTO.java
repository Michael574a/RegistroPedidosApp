package com.example.registropedidosapp;

public class PedidoDTO {
    private String nombre_cliente;
    private String telefono;
    private String direccion;
    private String detalle;
    private String tipo_pago;
    private double latitud;
    private double longitud;
    private String estado;
    private String foto_path;
    private int idLocal;
    private String fecha;



    public PedidoDTO(String nombre, String tel, String dir, String det, String pago, double lat, double lon, String foto) {
        this.nombre_cliente = nombre;
        this.telefono = tel;
        this.direccion = dir;
        this.detalle = det;
        this.tipo_pago = pago;
        this.latitud = lat;
        this.longitud = lon;
        this.foto_path = foto;
    }

    public String getNombre_cliente() {
        return nombre_cliente;
    }

    public void setNombre_cliente(String nombre_cliente) {
        this.nombre_cliente = nombre_cliente;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public String getTipo_pago() {
        return tipo_pago;
    }

    public void setTipo_pago(String tipo_pago) {
        this.tipo_pago = tipo_pago;
    }

    public double getLatitud() {
        return latitud;
    }

    public void setLatitud(double latitud) {
        this.latitud = latitud;
    }

    public double getLongitud() {
        return longitud;
    }

    public void setLongitud(double longitud) {
        this.longitud = longitud;
    }

    public String getFoto_path() {
        return foto_path;
    }

    public void setFoto_path(String foto_path) {
        this.foto_path = foto_path;
    }

    public String getEstado() {
        return estado;
    }


    public void setEstado(String estado) {
        this.estado = estado;
    }

    public int getIdLocal() { return idLocal; }
    public void setIdLocal(int idLocal) { this.idLocal = idLocal; }
    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

}