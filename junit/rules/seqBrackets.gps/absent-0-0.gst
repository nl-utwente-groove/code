<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<gxl xmlns="http://www.gupro.de/GXL/gxl-1.0.dtd">
    <graph role="graph" edgeids="false" edgemode="directed" id="absent-0-0">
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
                <string>let:xs = [5, 8]</string>
            </attr>
        </edge>
        <edge from="b" to="b">
            <attr name="label">
                <string>let:x = 7</string>
            </attr>
        </edge>
        <edge from="b" to="b">
            <attr name="label">
                <string>flag:absent</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>type:Cell</string>
            </attr>
        </edge>
        <edge from="c" to="c">
            <attr name="label">
                <string>let:v = 5</string>
            </attr>
        </edge>
    </graph>
</gxl>
