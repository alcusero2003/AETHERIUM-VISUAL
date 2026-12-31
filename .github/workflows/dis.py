import subprocess,sys,re
cp=sys.argv[1]
def dis(cls,names):
    out=subprocess.run(['javap','-p','-c','-cp',cp,cls],capture_output=True,text=True).stdout
    for block in out.split('\n\n'):
        head=block.strip().split('\n')[0]
        if any(n+'(' in head for n in names):
            print(re.sub(r'(?m)^\s*\d+: ','  ',block))
J='net.minecraft.client.gui.screens.inventory.'
dis(J+'AbstractContainerScreen',['updateSlotWidgets','setSlotWidgets','updateScreenPositions','extractSlots','extractContents',' init','extractRenderState'])
dis(J+'InventoryScreen',['extractBackground','extractRenderState'])
dis('net.minecraft.client.gui.components.inventory.SlotWidget',['SlotWidget','extractWidgetRenderState'])
for c,pat in [(J+'InventoryScreen','extractEntity'),('net.minecraft.client.gui.GuiGraphicsExtractor','entity|blitSprite| item|itemDecorations')]:
    for l in subprocess.run(['javap','-cp',cp,c],capture_output=True,text=True).stdout.split('\n'):
        if re.search(pat,l): print(l)
