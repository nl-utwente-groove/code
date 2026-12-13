<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<gxl xmlns="http://www.gupro.de/GXL/gxl-1.0.dtd">
    <graph role="graph" edgeids="false" edgemode="directed" id="others-0">
        <attr name="$version">
            <string>curly</string>
        </attr>
        <node id="b">
            <attr name="layout">
                <string>80 80 60 30</string>
            </attr>
        </node>
        <node id="c">
            <attr name="layout">
                <string>340 80 60 30</string>
            </attr>
        </node>
        <edge from="b" to="b">
            <attr name="label">
                <string>type:Buf</string>
            </attr>
        </edge>
        <edge from="b" to="b">
            <attr name="label">
                <string>let:rs = realseq:[]</string>
            </attr>
        </edge>
        <edge from="b" to="b">
            <attr name="label">
                <string>let:ss = stringseq:[]</string>
            </attr>
        </edge>
        <edge from="b" to="b">
            <attr name="label">
                <string>let:bs = boolseq:[]</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>type:Cell</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>let:r = 2.5</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>let:s = "a"</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>let:t = true</string>
            </attr>
        </edge>
    </graph>
</gxl>
