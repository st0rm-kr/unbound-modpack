package dev.modmind.unbound_mega.client;

/** Integer GUI pixels. The 16-pixel item always fits inside the cell. */
public record CargoLayout(int left,int top,int pitch,int gap,int hotbar) {
    public static CargoLayout at(float scale,float ox,float oy) {
        int step=Math.max(18,Math.round(68*scale));
        int gap=Math.round(52*scale), hot=Math.round(12*scale);
        if(scale>=.25f) return new CargoLayout(Math.round(ox+72*scale),Math.round(oy+310*scale),step,gap,hot);
        int top=Math.round(oy+Math.clamp(1068*scale-7*step-gap-hot,300*scale,340*scale));
        return new CargoLayout(Math.round(ox+868*scale-4.5f*step),top,step,gap,hot);
    }
    public boolean contains(int x,int y,double mouseX,double mouseY) {
        int inset=(pitch-16)/2;
        double a=mouseX-x+inset,b=mouseY-y+inset;
        return a>=0 && b>=0 && a<pitch && b<pitch;
    }
    public int x(int i) { return left+i%9*pitch+(pitch-16)/2; }
    public int y(int i) { return top+i/9*pitch+(pitch-16)/2+(i>=27?gap:0)+(i>=54?hotbar:0); }
}
