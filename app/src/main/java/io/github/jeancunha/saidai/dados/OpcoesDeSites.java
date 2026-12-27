package io.github.jeancunha.saidai.dados;

import java.util.List;

/** O que o bloqueio de sites deve barrar. */
public final class OpcoesDeSites {

    public final boolean ligado;
    public final boolean adultos;
    /** Barrar o site de um app enquanto o próprio app estiver bloqueado. */
    public final boolean sitesDosApps;
    public final List<String> meus;

    public OpcoesDeSites(boolean ligado, boolean adultos, boolean sitesDosApps, List<String> meus) {
        this.ligado = ligado;
        this.adultos = adultos;
        this.sitesDosApps = sitesDosApps;
        this.meus = List.copyOf(meus);
    }

    static OpcoesDeSites padrao() { return new OpcoesDeSites(false, true, true, List.of()); }

    public OpcoesDeSites comLigado(boolean v) { return new OpcoesDeSites(v, adultos, sitesDosApps, meus); }

    public OpcoesDeSites comAdultos(boolean v) { return new OpcoesDeSites(ligado, v, sitesDosApps, meus); }

    public OpcoesDeSites comSitesDosApps(boolean v) { return new OpcoesDeSites(ligado, adultos, v, meus); }

    public OpcoesDeSites comMeus(List<String> v) { return new OpcoesDeSites(ligado, adultos, sitesDosApps, v); }
}
