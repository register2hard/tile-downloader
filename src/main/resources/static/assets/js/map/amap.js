var initData = {
	type : 'amap',
	northwest : {
		lng : null,
		lat : null
	},
	southeast : {
		lng : null,
		lat : null
	}
};

var map, districtSearch, downText, mouseTool;

// 绘制覆盖物
var overlays = [];

$(function() {
	map = new AMap.Map('amap', {
		viewMode : '2D',
		center : [ 116.397162, 39.908935 ],
		zoom : 3,
		zooms : [ 3, 20 ],
		expandZoomRange : true,
		doubleClickZoom : false,
		resizeEnable : true,
		showIndoorMap : false// 隐藏地图自带的室内地图图层
	});

	districtSearch = new AMap.DistrictSearch({});

	mouseTool = new AMap.MouseTool(map);

	mouseTool.on('draw',function(e){
		clearOverlays();
		closeDraw();
		overlays.push(e.obj);

		calDownloadBounds(e.obj.getBounds());
	});

	$('[name="func"]').change(function () {
		draw($(this).val());
	});

	downText = new AMap.Text({
		text : '点击下载'
	});
	downText.on('click', function() {
		window.parent.download();
	});
	
	window.parent.setAllowZooms(3, 20);
});

function clickTree(treeNode) {
	var name = treeNode.oldname ? treeNode.oldname : treeNode.name;
	districtSearch.setLevel(treeNode.level);
	districtSearch.setExtensions('all');
	districtSearch.setSubdistrict(0);
	districtSearch.search(name,
		function(status, result) {
			if(result.districtList === undefined || result.districtList === null || result.districtList.length === 0) {
				window.parent.layui.layer.alert('未获取到“' + name + '”的边界数据', {
					icon: 2
				});
				return;
			}
			map.clearMap();
			var boundaries = result.districtList[0].boundaries;
			var maxArea = 0;
			var polygon = null;
			for(var i in boundaries) {
				var tmp = new AMap.Polygon({
					path : boundaries[i],
					fillColor : '#0000ff',
					fillOpacity : 0.1,
					strokeColor : '#0000ff',
					strokeOpacity : 0.6,
					map : map
				});
				if(tmp.getArea() > maxArea) {
					maxArea = tmp.getArea();
					polygon = tmp;
				}
			}

			calDownloadBounds(polygon.getBounds());
			map.setFitView(polygon);
		}
	)
}

/**
 * 绘制
 */
function draw(type){
	switch(type){
		// case 'marker': {
		// 	mouseTool.marker({
		// 		//同Marker的Option设置
		// 	});
		// 	break;
		// }
		// case 'polyline': {
		// 	mouseTool.polyline({
		// 		strokeColor:'#80d8ff'
		// 		//同Polyline的Option设置
		// 	});
		// 	break;
		// }
		case 'polygon': {
			mouseTool.polygon({
				fillColor:'#00b0ff',
				strokeColor:'#80d8ff'
				//同Polygon的Option设置
			});
			break;
		}
		case 'rectangle': {
			mouseTool.rectangle({
				fillColor:'#00b0ff',
				strokeColor:'#80d8ff'
				//同Polygon的Option设置
			});
			break;
		}
		case 'circle': {
			mouseTool.circle({
				fillColor:'#00b0ff',
				strokeColor:'#80d8ff'
				//同Circle的Option设置
			});
			break;
		}
	}
}

/**
 * 清除覆盖物
 */
function clearOverlays() {
	map.remove(overlays);
	overlays.length = 0;
}

/**
 * 关闭绘制
 */
function closeDraw() {
	mouseTool.close(false);
	$('[name="func"]:checked').attr('checked', false);
}

/**
 * 计算下载边界，并初始化下载按钮
 */
function calDownloadBounds(bounds) {
	var boundsNorthWest = bounds.getNorthWest(); // 西北
	var boundsSouthEast = bounds.getSouthEast(); // 东南
	initData.northwest.lng = boundsNorthWest.getLng();
	initData.northwest.lat = boundsNorthWest.getLat();
	initData.southeast.lng = boundsSouthEast.getLng();
	initData.southeast.lat = boundsSouthEast.getLat();

	window.parent.calTileCount();

	downText.setPosition(bounds.getCenter());
	downText.setMap(map);
}