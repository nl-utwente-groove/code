<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<gxl xmlns="http://www.gupro.de/GXL/gxl-1.0.dtd">
    <graph role="graph" edgeids="false" edgemode="directed" id="start-adopt">
        <attr name="$version">
            <string>curly</string>
        </attr>
        <node id="n0">
            <attr name="layout">
                <string>60 60 19 19</string>
            </attr>
        </node>
        <node id="n1">
            <attr name="layout">
                <string>60 200 19 19</string>
            </attr>
        </node>
        <node id="n2">
            <attr name="layout">
                <string>200 60 19 19</string>
            </attr>
        </node>
        <node id="n3">
            <attr name="layout">
                <string>200 160 19 19</string>
            </attr>
        </node>
        <node id="n4">
            <attr name="layout">
                <string>200 240 19 19</string>
            </attr>
        </node>
        <node id="n5">
            <attr name="layout">
                <string>340 100 19 19</string>
            </attr>
        </node>
        <node id="n6">
            <attr name="layout">
                <string>340 240 19 19</string>
            </attr>
        </node>
        <edge from="n0" to="n0">
            <attr name="label">
                <string>type:T</string>
            </attr>
        </edge>
        <edge from="n1" to="n1">
            <attr name="label">
                <string>type:T</string>
            </attr>
        </edge>
        <edge from="n2" to="n2">
            <attr name="label">
                <string>type:P</string>
            </attr>
        </edge>
        <edge from="n3" to="n3">
            <attr name="label">
                <string>type:P</string>
            </attr>
        </edge>
        <edge from="n4" to="n4">
            <attr name="label">
                <string>type:P</string>
            </attr>
        </edge>
        <edge from="n5" to="n5">
            <attr name="label">
                <string>type:Q</string>
            </attr>
        </edge>
        <edge from="n6" to="n6">
            <attr name="label">
                <string>type:Q</string>
            </attr>
        </edge>
        <edge from="n0" to="n2">
            <attr name="label">
                <string>has</string>
            </attr>
        </edge>
        <edge from="n1" to="n3">
            <attr name="label">
                <string>has</string>
            </attr>
        </edge>
        <edge from="n1" to="n4">
            <attr name="label">
                <string>has</string>
            </attr>
        </edge>
        <edge from="n2" to="n5">
            <attr name="label">
                <string>next</string>
            </attr>
        </edge>
        <edge from="n3" to="n5">
            <attr name="label">
                <string>next</string>
            </attr>
        </edge>
        <edge from="n4" to="n6">
            <attr name="label">
                <string>next</string>
            </attr>
        </edge>
    </graph>
</gxl>
