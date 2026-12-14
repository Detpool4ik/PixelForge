package com.example.pixelforge
import kotlin.math.*
object PixelLogic {
    fun fill(next:IntArray,w:Int,h:Int,x:Int,y:Int,color:Int) {
        if(x !in 0 until w || y !in 0 until h) return
            val target = next[y*w+x]
            if (target == color) return
            val queue = IntArray(next.size); var head = 0; var tail = 0
            fun add(i: Int) { if (next[i] == target) { next[i] = color; queue[tail++] = i } }
            add(y*w+x)
            while (head < tail) { val i = queue[head++]; if(i%w>0) add(i-1); if(i%w<w-1) add(i+1); if(i>=w) add(i-w); if(i<next.size-w) add(i+w) }
    }
    fun stroke(next:IntArray,w:Int,h:Int,x:Int,y:Int,previous:Pair<Int,Int>?,brush:Int,color:Int) {
        if(x !in 0 until w || y !in 0 until h) return
            val px = if (previous == null) x else previous.first
            val py = if (previous == null) y else previous.second
            val steps = max(abs(x-px),abs(y-py)).coerceAtLeast(1)
            for (i in 0..steps) {
                val cx = (px+(x-px)*i.toFloat()/steps).roundToInt(); val cy = (py+(y-py)*i.toFloat()/steps).roundToInt()
                for (dy in 0 until brush) for (dx in 0 until brush) {
                    val a = cx+dx-brush/2; val b = cy+dy-brush/2
                    if(a in 0 until w && b in 0 until h) next[b*w+a] = color
                }
            }
    }
    fun nearest(pixel:Int,colors:IntArray):Int {
        require(colors.isNotEmpty())
        fun channel(c:Int,shift:Int) = (c ushr shift) and 255
        var best=colors[0]
        var distance=Int.MAX_VALUE
        for(c in colors) {
            val r=channel(pixel,16)-channel(c,16)
            val g=channel(pixel,8)-channel(c,8)
            val b=channel(pixel,0)-channel(c,0)
            val d=r*r+g*g+b*b
            if(d<distance) { distance=d; best=c }
        }
        return (pixel and 0xFF000000.toInt()) or (best and 0xFFFFFF)
    }
}
