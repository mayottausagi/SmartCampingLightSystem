var android;
var sections;
var components;

var init = () => {
    sections = new class {
        top = new class {
            target = document.querySelector(".section-top");
        };
        middle = new class {
            target = document.querySelector(".section-middle");
            controls = this.target.querySelectorAll(".controls");
        };
        bottom = new class {
            target = document.querySelector(".section-bottom");
            console = this.target.querySelector(".console");
        };
        cover = new class {
            target = document.querySelector(".section-cover");

            start = (callback = null) => {
                this.target.classList.remove("hide");

                this.target.addEventListener("click",
                    e => {
                        let entity = e.target;

                        this.end(callback);
                    }
                );
            };

            end = (callback = null) => {
                if(callback != null){ callback(); };
                this.target.classList.add("hide");
            };
        };
    };

    components = new class {
        list = new class {
            target = document.querySelector(".list");

            income = (data, callback = null) => {
                let block = document.createElement("div");
                    block.classList.add("block");
                    block.classList.add("block-sz-f");
                    block.classList.add("btn");
                    block.classList.add("font");
                    block.classList.add("font-sz-20");
                    block.classList.add("mg-t-10");
                    block.setAttribute("value", data.value);
                    block.innerText = data.title;
                    block.addEventListener("click", e => { return callback != null ? callback(data) : callback; });
                this.target.appendChild(block);
            }

            start = (callback = null) => {
                this.target.parentElement.classList.remove("hide");

                return () => this.end(callback);
            }

            end = (callback = null) => {
                if(callback != null){ callback(); };
                this.target.parentElement.classList.add("hide");
                this.target.innerHTML = "";
            }
        }
    };

    android = JSBridge;
    android.device = null;
    android.actions = {
        BT: {
            device_find: true,
            device_bond: true,
            device_list: true,
            device_set: true,
            device_clear: true,
            device_data: false
        }
    };
    Object.keys(android.actions).forEach(actions => { android.actions[actions].default = Object.assign({}, android.actions[actions]); });
    android.actions.init = () => { Object.keys(android.actions).forEach(actions => { Object.assign(android.actions[actions], { ...android.actions[actions], ...android.actions[actions].default }); }); }

    android.receive = json => {
        let response = JSON.parse(json);
        let entity = response.entity;
        let action = response.action;
        let data = response.data;

        if(android.actions[entity][action]){
            switch(entity) {
                case "BT":
                    switch(action) {
                        case "device_find":
                            data.forEach(device => {
                                components.list.income({
                                    title: device.name.replaceAll("@SCL", ""),
                                    value: device.address,
                                    raw: device
                                }, device => {
                                    android.BT("bindDevice", JSON.stringify(device.raw));
                                });
                            });
                            break;
                        case "device_bond":
                            sections.cover.end(components.list.end());
                            break;
                        case "device_list":
                            data.forEach(device => {
                                components.list.income({
                                    title: device.name.replaceAll("@SCL", ""),
                                    value: device.address,
                                    raw: device
                                }, device => {
                                    android.BT("setDevice", JSON.stringify(device.raw));
                                });
                            });
                            break;
                        case "device_set": 
                            android.device = data.shift();
                            sections.top.target.querySelector("#device_find").classList.add("hide");
                            sections.top.target.querySelector("#device_list").classList.add("hide");
                            sections.top.target.querySelector("#device_find_hide").classList.remove("hide");
                            sections.top.target.querySelector("#device_clear").classList.remove("hide");
                            sections.middle.controls.forEach(control => { control.classList.remove("hide"); });
                            sections.bottom.console.classList.remove("hide");
                            sections.cover.end(components.list.end());
                            break;
                        case "device_clear":
                            sections.top.target.querySelector("#device_list").classList.remove("hide");
                            sections.top.target.querySelector("#device_find").classList.remove("hide");
                            sections.top.target.querySelector("#device_find_hide").classList.add("hide");
                            sections.top.target.querySelector("#device_clear").classList.add("hide");
                            sections.middle.controls.forEach(control => { control.classList.add("hide"); });
                            sections.bottom.console.classList.add("hide");
                            sections.bottom.console.innerText = "";
                            android.device = null;
                            break;
                        case "device_data":
                            let response = "";
                            data.forEach(sensor => {
                                response += `lattitude: ${sensor.lattitude}`;
                                response += `\n`;
                                response += `logtitude: ${sensor.logtitude}`;
                            });
                            sections.bottom.console.innerText = response;
                            break;
                    }
                    break;
            }
        } else {
            switch(entity) {
                case "BT":
                    switch(action) {
                        case "device_data":
                            let response = "";
                            sections.bottom.console.innerText = response;
                            break;
                    }
                    break;
            }
        }
    };

    document.querySelector("#device_find.btn")
        .addEventListener("click",
            e => {
                let entity = e.target;
                android.actions.init();
                sections.cover.start(components.list.start(() => android.BT("findDevices", JSON.stringify({ "status": "stop" }))));
                android.BT("findDevices", JSON.stringify({ "status": "start" }));
            }
        );
    
    document.querySelector("#device_list.btn")
        .addEventListener("click",
            e => {
                let entity = e.target;
                android.actions.init();
                sections.cover.start(components.list.start());
                android.BT("listDevices", JSON.stringify({}));
            }
        );

    document.querySelector("#device_clear.btn")
        .addEventListener("click",
            e => {
                let entity = e.target;
                android.actions.init();
                android.BT("clearDevice", JSON.stringify({}));
            }
        );

    document.querySelector("#led_on.btn")
        .addEventListener("click",
            e => {
                let entity = e.target;
                android.actions.init();
                android.BT("broadcast", JSON.stringify({ "device": android.device, "command": "LED.ON" }));
            }
        );    

    document.querySelector("#led_off.btn")
        .addEventListener("click",
            e => {
                let entity = e.target;
                android.BT("broadcast", JSON.stringify({ "device": android.device, "command": "LED.OFF" }));
            }
        );    

    document.querySelector("#sos_on.btn")
        .addEventListener("click",
            e => {
                let entity = e.target;
                android.actions.init();
                android.BT("broadcast", JSON.stringify({ "device": android.device, "command": "SOS.ON" }));
            }
        );     

    document.querySelector("#sos_off.btn")
        .addEventListener("click",
            e => {
                let entity = e.target;
                android.BT("broadcast", JSON.stringify({ "device": android.device, "command": "SOS.OFF" }));
            }
        );     

    document.querySelector("#gps_on.btn")
        .addEventListener("click",
            e => {
                let entity = e.target;
                android.actions.init();
                android.actions.BT.device_data = true;
                android.BT("broadcast", JSON.stringify({ "device": android.device, "command": "GPS.ON" }));
            }
        );  

    document.querySelector("#gps_off.btn")
        .addEventListener("click",
            e => {
                let entity = e.target;
                android.actions.BT.device_data = false;
                android.BT("broadcast", JSON.stringify({ "device": android.device, "command": "GPS.OFF" }));
                sections.bottom.console.innerText = "";
            }
        );  

    document.querySelector("#mix_on.btn")
        .addEventListener("click",
            e => {
                let entity = e.target;
                android.actions.init();
                android.actions.BT.device_data = true;
                android.BT("broadcast", JSON.stringify({ "device": android.device, "command": "MIX.ON" }));
            }
        );  

    document.querySelector("#mix_off.btn")
        .addEventListener("click",
            e => {
                let entity = e.target;
                android.actions.BT.device_data = false;
                android.BT("broadcast", JSON.stringify({ "device": android.device, "command": "MIX.OFF" }));
                sections.bottom.console.innerText = "";
            }
        );  
}

window.onload = init;

// if (document.readyState === "complete"){
//     init();
// } else {
//     document.addEventListener("interactive", init, false);
//     document.addEventListener("complete", init, false);
// }