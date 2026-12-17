package kr.blackr.split.addons;
public class AddonDiscovery { public static class Addon { public boolean showTitle; public String title; private final String id; public Addon(){this("fake");} public Addon(String id){this.id=id;} public String key(){return id;} } }
